package com.auth.backend.service.impl;

import com.auth.backend.dto.ChatRequestDTO;
import com.auth.backend.dto.ChatResponseDTO;
import com.auth.backend.dto.ChatResponseDTO.ChatAction;
import com.auth.backend.dto.OrderDTO;
import com.auth.backend.dto.ToyDTO;
import com.auth.backend.entity.*;
import com.auth.backend.repository.CouponRepository;
import com.auth.backend.repository.OrderRepository;
import com.auth.backend.repository.ToyRepository;
import com.auth.backend.repository.UserRepository;
import com.auth.backend.service.ChatService;
import com.auth.backend.service.OrderService;
import com.auth.backend.service.WishlistService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Agentic Hybrid RAG Toy Store Assistant.
 * Supports:
 * - Retrieval over MySQL 850+ toys, active coupons, customer orders, and conversation follow-ups
 * - Live execution of tasks: Add to Toy Box, Save to Wishlist, Apply Storefront Filters,
 *   Compare Toys, Cancel Latest Pending Order, Switch Dark/Light Mode, and Page Navigation
 * - Hugging Face Space (/gradio_api/call/<endpoint>), Hugging Face Inference Router, and Local MySQL RAG fallback
 */
@Service
public class ChatServiceImpl implements ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatServiceImpl.class);

    private static final Pattern UNDER_PRICE_PATTERN =
            Pattern.compile("(?:under|below|less than|within|upto|up to|max|budget)\\s*₹?\\s*(\\d[\\d,]*)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ABOVE_PRICE_PATTERN =
            Pattern.compile("(?:above|over|more than|min|starting)\\s*₹?\\s*(\\d[\\d,]*)", Pattern.CASE_INSENSITIVE);
    private static final Pattern BETWEEN_PRICE_PATTERN =
            Pattern.compile("between\\s*₹?\\s*(\\d[\\d,]*)\\s*(?:and|to|-)\\s*₹?\\s*(\\d[\\d,]*)", Pattern.CASE_INSENSITIVE);
    private static final Pattern AGE_NUMBER_PATTERN =
            Pattern.compile("(?:age|for|kid|child|years?|yrs?)\\s*(\\d{1,2})(?!\\d{2})", Pattern.CASE_INSENSITIVE);
    private static final Pattern ACTION_TAG_PATTERN =
            Pattern.compile("\\[ACTION:([A-Z_]+)(?:\\|([^\\]]*))?]");

    private static final List<String> KNOWN_KEYWORDS = List.of(
            "lego", "hot wheels", "barbie", "nerf", "disney", "funskool", "fisher-price",
            "play-doh", "rubik", "squishmallows", "vtech", "aurora", "ravensburger",
            "melissa", "drone", "robot", "chess", "monopoly", "spider", "batman", "star wars",
            "falcon", "teddy", "kitchen", "scooter", "cricket", "microscope", "slime"
    );

    private final ToyRepository toyRepository;
    private final CouponRepository couponRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final WishlistService wishlistService;
    private final OrderService orderService;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    @Value("${hf.space.url:}")
    private String hfSpaceUrl;

    @Value("${hf.space.endpoint:rag_chat}")
    private String hfSpaceEndpoint;

    @Value("${hf.api.token:}")
    private String hfApiToken;

    @Value("${hf.model:Qwen/Qwen2.5-7B-Instruct}")
    private String hfModel;

    @Value("${hf.router.url:https://router.huggingface.co/v1/chat/completions}")
    private String hfRouterUrl;

    public ChatServiceImpl(ToyRepository toyRepository,
                           CouponRepository couponRepository,
                           OrderRepository orderRepository,
                           UserRepository userRepository,
                           WishlistService wishlistService,
                           OrderService orderService,
                           ObjectMapper objectMapper) {
        this.toyRepository = toyRepository;
        this.couponRepository = couponRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.wishlistService = wishlistService;
        this.orderService = orderService;
        this.objectMapper = objectMapper;

        SimpleClientHttpRequestFactory rf = new SimpleClientHttpRequestFactory();
        rf.setConnectTimeout(6000);
        rf.setReadTimeout(20000);
        this.restClient = RestClient.builder().requestFactory(rf).build();
    }

    @Override
    public Map<String, Object> getChatStatus() {
        boolean spaceConfigured = isSpaceConfigured(hfSpaceUrl);
        boolean routerConfigured = hasText(hfApiToken);
        String activeMode = spaceConfigured ? "HF_SPACE_RAG"
                : (routerConfigured ? "HF_ROUTER_RAG" : "LOCAL_MYSQL_RAG");
        return Map.of(
                "configured", spaceConfigured || routerConfigured,
                "mode", activeMode,
                "spaceUrl", spaceConfigured ? normalizeBaseUrl(hfSpaceUrl) : "",
                "model", hfModel,
                "catalogSize", toyRepository.count()
        );
    }

    @Override
    @Transactional
    public ChatResponseDTO askAssistant(ChatRequestDTO request, String userEmail) {
        String userMessage = request.getMessage().trim();
        QueryCriteria criteria = parseCriteria(userMessage);

        List<Toy> previousToys = resolvePreviousToys(request.getLastShownToyIds());
        List<Toy> matchedToys = resolveToysForTurn(criteria, previousToys);
        List<ToyDTO> suggestedToys = matchedToys.stream()
                .map(ToyDTO::fromEntity)
                .collect(Collectors.toList());

        List<Coupon> activeCoupons = couponRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(Coupon::isActive)
                .filter(c -> c.getExpiryDate() == null || !c.getExpiryDate().isBefore(LocalDate.now()))
                .filter(c -> c.getUsageLimit() <= 0 || c.getUsedCount() < c.getUsageLimit())
                .limit(4)
                .collect(Collectors.toList());

        List<Order> recentOrders = Collections.emptyList();
        if (hasText(userEmail)) {
            recentOrders = userRepository.findByEmail(userEmail)
                    .map(u -> orderRepository.findByUserIdOrderByCreatedAtDesc(u.getId())
                            .stream().limit(3).collect(Collectors.toList()))
                    .orElse(Collections.emptyList());
        }

        // Execute / plan deterministic task actions requested by user
        List<ChatAction> actions = new ArrayList<>();
        String taskSummary = executeAndBuildActions(userMessage, criteria, matchedToys, previousToys, recentOrders, userEmail, actions);

        List<String> citations = new ArrayList<>();
        citations.add("Catalog DB (" + matchedToys.size() + " toys)");
        if (criteria.couponIntent && !activeCoupons.isEmpty()) citations.add("Active Coupons");
        if ((criteria.orderIntent || criteria.cancelOrderIntent) && !recentOrders.isEmpty()) citations.add("My Orders");
        if (criteria.storeOrPolicyIntent) citations.add("PlayWonder Care & Stores");
        if (!actions.isEmpty()) citations.add("Executed Store Action");

        String ragContext = buildRagContext(matchedToys, previousToys, activeCoupons, recentOrders, criteria, taskSummary);
        String effectiveSpaceUrl = hasText(request.getCustomSpaceUrl()) ? request.getCustomSpaceUrl() : hfSpaceUrl;

        // Tier 1: Hugging Face Spaces Gradio API
        if (isSpaceConfigured(effectiveSpaceUrl)) {
            String spaceReply = callHuggingFaceSpace(effectiveSpaceUrl, userMessage, ragContext);
            if (hasText(spaceReply)) {
                String cleanReply = parseAndMergeModelActions(spaceReply, matchedToys, actions);
                return new ChatResponseDTO(cleanReply, "HF_SPACE_RAG", matchedToys.size(), suggestedToys, citations, actions);
            }
        }

        // Tier 2: Hugging Face Inference Router
        if (hasText(hfApiToken)) {
            String routerReply = callHuggingFaceRouter(userMessage, ragContext, request.getHistory());
            if (hasText(routerReply)) {
                String cleanReply = parseAndMergeModelActions(routerReply, matchedToys, actions);
                return new ChatResponseDTO(cleanReply, "HF_ROUTER_RAG", matchedToys.size(), suggestedToys, citations, actions);
            }
        }

        // Tier 3: Conversational & Action-Capable Local MySQL RAG Fallback
        String localReply = synthesizeLocalRagReply(userMessage, criteria, matchedToys, previousToys, activeCoupons, recentOrders, taskSummary);
        return new ChatResponseDTO(localReply, "LOCAL_MYSQL_RAG", matchedToys.size(), suggestedToys, citations, actions);
    }

    private List<Toy> resolvePreviousToys(List<Long> lastShownToyIds) {
        if (lastShownToyIds == null || lastShownToyIds.isEmpty()) return Collections.emptyList();
        List<Toy> found = toyRepository.findAllById(lastShownToyIds);
        Map<Long, Toy> byId = found.stream().collect(Collectors.toMap(Toy::getId, t -> t));
        return lastShownToyIds.stream().map(byId::get).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private List<Toy> resolveToysForTurn(QueryCriteria c, List<Toy> previousToys) {
        if ((c.compareIntent || c.detailsIntent || c.addCartIntent || c.wishlistIntent)
                && !previousToys.isEmpty()
                && c.category == null && c.ageGroup == null && c.keywordQuery == null && c.maxPrice == null) {
            return previousToys;
        }
        return retrieveMatchingToys(c);
    }

    private List<Toy> retrieveMatchingToys(QueryCriteria c) {
        Sort sort = c.cheapestSort
                ? Sort.by(Sort.Order.asc("price"), Sort.Order.desc("rating"))
                : Sort.by(Sort.Order.desc("featured"), Sort.Order.desc("rating"), Sort.Order.asc("id"));
        PageRequest top5 = PageRequest.of(0, 5, sort);

        List<Toy> hits = queryTopToys(c.category, c.ageGroup, c.minPrice, c.maxPrice, c.keywordQuery, top5);
        if (hits.isEmpty() && c.keywordQuery != null) {
            hits = queryTopToys(c.category, c.ageGroup, c.minPrice, c.maxPrice, null, top5);
        }
        if (hits.isEmpty() && (c.category != null || c.ageGroup != null)) {
            hits = queryTopToys(c.category, null, c.minPrice, c.maxPrice, null, top5);
        }
        if (hits.isEmpty()) {
            hits = queryTopToys(null, null, null, null, null, top5);
        }
        return hits;
    }

    private List<Toy> queryTopToys(ToyCategory category, String ageGroup, BigDecimal minPrice,
                                   BigDecimal maxPrice, String query, PageRequest pageable) {
        return toyRepository.searchToysPaged(
                category, ageGroup, null, null, null, null,
                Boolean.TRUE, null, minPrice, maxPrice, query, pageable
        ).getContent();
    }

    private String executeAndBuildActions(String message, QueryCriteria c, List<Toy> matchedToys,
                                          List<Toy> previousToys, List<Order> recentOrders,
                                          String userEmail, List<ChatAction> actions) {
        String lower = message.toLowerCase(Locale.ROOT);
        StringBuilder summary = new StringBuilder();

        // 1. Add to Cart / Toy Box task
        if (c.addCartIntent && !matchedToys.isEmpty()) {
            Toy target = pickReferencedToy(lower, matchedToys, previousToys, c.cheapestSort);
            if (target != null && target.getStockQuantity() > 0) {
                Map<String, Object> payload = new HashMap<>();
                payload.put("toy", ToyDTO.fromEntity(target));
                actions.add(new ChatAction("ADD_TO_CART", "Added " + target.getName() + " to Toy Box", true, payload));
                summary.append("Action executed: Added ").append(target.getName()).append(" (₹").append(target.getPrice()).append(") to customer's Toy Box.\n");
            }
        }

        // 2. Save to MySQL Wishlist task
        if (c.wishlistIntent && !matchedToys.isEmpty() && hasText(userEmail)) {
            Toy target = pickReferencedToy(lower, matchedToys, previousToys, c.cheapestSort);
            if (target != null) {
                wishlistService.toggleWishlist(target.getId(), userEmail);
                actions.add(new ChatAction("REFRESH_WISHLIST", "Saved " + target.getName() + " to MySQL Wishlist", true, Map.of("toyId", target.getId())));
                summary.append("Action executed: Toggled ").append(target.getName()).append(" in customer's MySQL wishlist.\n");
            }
        }

        // 3. Apply Storefront Filter task
        if (c.applyFilterIntent && (c.category != null || c.ageGroup != null || c.maxPrice != null || c.keywordQuery != null)) {
            Map<String, Object> filterPayload = new HashMap<>();
            filterPayload.put("category", c.category != null ? c.category.name() : "all");
            filterPayload.put("ageGroup", c.ageGroup != null ? c.ageGroup : "all");
            filterPayload.put("priceBracket", mapPriceBracket(c.minPrice, c.maxPrice));
            filterPayload.put("search", c.keywordQuery != null ? c.keywordQuery : "");
            filterPayload.put("sortBy", c.cheapestSort ? "price-low" : "featured");
            actions.add(new ChatAction("APPLY_FILTER", "Filtered Storefront Grid", true, filterPayload));
            summary.append("Action executed: Applied live filters on the storefront catalog page.\n");
        }

        // 4. Open Toy Box / Navigation / Theme Switch
        if (lower.contains("open cart") || lower.contains("open toy box") || lower.contains("show cart") || lower.contains("view cart")) {
            actions.add(new ChatAction("OPEN_TOY_BOX", "Opened Toy Box Drawer", true, Map.of()));
            summary.append("Action executed: Opened customer's Toy Box drawer.\n");
        }
        if (lower.contains("dark mode") || lower.contains("dark theme")) {
            actions.add(new ChatAction("SET_THEME", "Switched to Dark Mode", true, Map.of("theme", "dark")));
            summary.append("Action executed: Switched theme to Dark Mode.\n");
        } else if (lower.contains("light mode") || lower.contains("light theme")) {
            actions.add(new ChatAction("SET_THEME", "Switched to Light Mode", true, Map.of("theme", "light")));
            summary.append("Action executed: Switched theme to Light Mode.\n");
        }
        if (lower.contains("open orders") || lower.contains("go to orders") || lower.contains("my orders page")) {
            actions.add(new ChatAction("NAVIGATE", "Opened My Orders", true, Map.of("path", "/orders")));
        } else if (lower.contains("open profile") || lower.contains("my profile") || lower.contains("edit address")) {
            actions.add(new ChatAction("NAVIGATE", "Opened My Profile", true, Map.of("path", "/profile")));
        }

        // 5. Cancel latest PENDING / CONFIRMED order on explicit command
        if (c.cancelOrderIntent && hasText(userEmail)) {
            Optional<Order> cancellable = recentOrders.stream()
                    .filter(o -> o.getStatus() == OrderStatus.PENDING || o.getStatus() == OrderStatus.CONFIRMED)
                    .findFirst();
            if (cancellable.isPresent()) {
                OrderDTO cancelled = orderService.cancelMyOrder(cancellable.get().getId(), userEmail);
                actions.add(new ChatAction("NAVIGATE", "Cancelled " + cancelled.getOrderNumber(), false, Map.of("path", "/orders")));
                summary.append("Action executed: Cancelled order ").append(cancelled.getOrderNumber()).append(" and automatically restored toy stock.\n");
            } else {
                summary.append("Cancellation check: No PENDING or CONFIRMED orders found to cancel.\n");
            }
        }

        return summary.toString();
    }

    private Toy pickReferencedToy(String lower, List<Toy> matchedToys, List<Toy> previousToys, boolean cheapest) {
        List<Toy> pool = !previousToys.isEmpty() && (lower.contains("first") || lower.contains("second") || lower.contains("third") || lower.contains("#1") || lower.contains("#2") || lower.contains("#3") || lower.contains("1st") || lower.contains("2nd"))
                ? previousToys
                : matchedToys;
        if (pool.isEmpty()) return null;
        if (lower.contains("second") || lower.contains("#2") || lower.contains("2nd")) {
            return pool.size() >= 2 ? pool.get(1) : pool.get(0);
        }
        if (lower.contains("third") || lower.contains("#3") || lower.contains("3rd")) {
            return pool.size() >= 3 ? pool.get(2) : pool.get(0);
        }
        if (cheapest) {
            return pool.stream().min(Comparator.comparing(Toy::getPrice)).orElse(pool.get(0));
        }
        return pool.get(0);
    }

    private String mapPriceBracket(BigDecimal minPrice, BigDecimal maxPrice) {
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.valueOf(1000)) <= 0) return "under-1000";
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.valueOf(3000)) <= 0) return "1000-3000";
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.valueOf(6000)) <= 0) return "3000-6000";
        if (minPrice != null && minPrice.compareTo(BigDecimal.valueOf(6000)) >= 0) return "above-6000";
        return "all";
    }

    private String callHuggingFaceSpace(String spaceUrl, String userMessage, String ragContext) {
        try {
            String base = normalizeBaseUrl(spaceUrl);
            String endpoint = (hfSpaceEndpoint == null || hfSpaceEndpoint.isBlank()) ? "rag_chat" : hfSpaceEndpoint.trim();
            String postUrl = base + "/gradio_api/call/" + endpoint;

            Map<String, Object> payload = Map.of("data", List.of(userMessage, ragContext));
            RestClient.RequestBodySpec req = restClient.post().uri(postUrl)
                    .contentType(MediaType.APPLICATION_JSON);
            if (hasText(hfApiToken)) {
                req = req.header("Authorization", "Bearer " + hfApiToken.trim());
            }

            String postBody = req.body(payload).retrieve().body(String.class);
            if (!hasText(postBody)) return null;

            JsonNode postJson = objectMapper.readTree(postBody);
            String eventId = postJson.path("event_id").asText("");
            if (!hasText(eventId)) return null;

            String getUrl = postUrl + "/" + eventId;
            RestClient.RequestHeadersSpec<?> getReq = restClient.get().uri(getUrl);
            if (hasText(hfApiToken)) {
                getReq = getReq.header("Authorization", "Bearer " + hfApiToken.trim());
            }

            String sseBody = getReq.retrieve().body(String.class);
            return extractGradioSseReply(sseBody);
        } catch (Exception ex) {
            log.warn("Hugging Face Space call failed ({}); falling back gracefully", ex.getMessage());
            return null;
        }
    }

    private String extractGradioSseReply(String sseBody) {
        if (!hasText(sseBody)) return null;
        String[] lines = sseBody.split("\\r?\\n");
        boolean nextDataIsComplete = false;
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("event:")) {
                nextDataIsComplete = trimmed.contains("complete");
            } else if (nextDataIsComplete && trimmed.startsWith("data:")) {
                String jsonPart = trimmed.substring(5).trim();
                try {
                    JsonNode dataArr = objectMapper.readTree(jsonPart);
                    if (dataArr.isArray() && !dataArr.isEmpty()) {
                        String text = dataArr.get(0).asText("");
                        if (hasText(text)) return text.trim();
                    }
                } catch (Exception ignored) {
                    return jsonPart;
                }
            }
        }
        return null;
    }

    private String callHuggingFaceRouter(String userMessage, String ragContext, List<ChatRequestDTO.ChatTurn> history) {
        try {
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of(
                    "role", "system",
                    "content", "You are PlayWonder AI, an interactive toy store assistant in India (currency ₹). "
                            + "Converse naturally, compare toys, answer follow-up questions, and ground all facts ONLY in the RETRIEVED STORE CONTEXT below.\n\n"
                            + ragContext
            ));
            if (history != null) {
                int start = Math.max(0, history.size() - 6);
                for (int i = start; i < history.size(); i++) {
                    ChatRequestDTO.ChatTurn turn = history.get(i);
                    if (hasText(turn.getRole()) && hasText(turn.getContent())) {
                        String role = "assistant".equalsIgnoreCase(turn.getRole()) ? "assistant" : "user";
                        messages.add(Map.of("role", role, "content", turn.getContent()));
                    }
                }
            }
            messages.add(Map.of("role", "user", "content", userMessage));

            Map<String, Object> body = Map.of(
                    "model", hfModel,
                    "messages", messages,
                    "max_tokens", 360,
                    "temperature", 0.4
            );

            String resp = restClient.post()
                    .uri(hfRouterUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + hfApiToken.trim())
                    .body(body)
                    .retrieve()
                    .body(String.class);

            if (!hasText(resp)) return null;
            JsonNode root = objectMapper.readTree(resp);
            String reply = root.path("choices").path(0).path("message").path("content").asText("");
            return hasText(reply) ? reply.trim() : null;
        } catch (Exception ex) {
            log.warn("Hugging Face Router call failed ({}); falling back to Local MySQL RAG", ex.getMessage());
            return null;
        }
    }

    private String parseAndMergeModelActions(String rawReply, List<Toy> matchedToys, List<ChatAction> actions) {
        Matcher m = ACTION_TAG_PATTERN.matcher(rawReply);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String actionType = m.group(1);
            String rawParams = m.group(2) != null ? m.group(2) : "";
            Map<String, String> kv = new HashMap<>();
            for (String pair : rawParams.split("\\|")) {
                int eq = pair.indexOf('=');
                if (eq > 0) kv.put(pair.substring(0, eq).trim(), pair.substring(eq + 1).trim());
            }
            boolean alreadyHas = actions.stream().anyMatch(a -> a.getType().equals(actionType));
            if (!alreadyHas) {
                if ("ADD_TO_CART".equals(actionType) && kv.containsKey("toyId")) {
                    long id = Long.parseLong(kv.get("toyId"));
                    matchedToys.stream().filter(t -> t.getId().equals(id)).findFirst()
                            .or(() -> toyRepository.findById(id))
                            .ifPresent(t -> actions.add(new ChatAction("ADD_TO_CART", "Added " + t.getName(), true, Map.of("toy", ToyDTO.fromEntity(t)))));
                } else if ("OPEN_TOY_BOX".equals(actionType)) {
                    actions.add(new ChatAction("OPEN_TOY_BOX", "Opened Toy Box", true, Map.of()));
                } else if ("SET_THEME".equals(actionType) && kv.containsKey("theme")) {
                    actions.add(new ChatAction("SET_THEME", "Theme updated", true, Map.of("theme", kv.get("theme"))));
                } else if ("NAVIGATE".equals(actionType) && kv.containsKey("path")) {
                    actions.add(new ChatAction("NAVIGATE", "Navigating", true, Map.of("path", kv.get("path"))));
                }
            }
            m.appendReplacement(sb, "");
        }
        m.appendTail(sb);
        return sb.toString().trim();
    }

    private String buildRagContext(List<Toy> toys, List<Toy> previousToys, List<Coupon> coupons,
                                   List<Order> orders, QueryCriteria c, String taskSummary) {
        StringBuilder sb = new StringBuilder();
        if (hasText(taskSummary)) {
            sb.append("[EXECUTED TASKS]\n").append(taskSummary).append("\n");
        }
        sb.append("[MATCHED IN-STOCK TOYS]\n");
        for (Toy t : toys) {
            sb.append(String.format("- ID:%d | %s (%s) | Cat:%s | Age:%s | Price:₹%s | Rating:%.1f (%d reviews) | Stock:%d | Material:%s | Cert:%s | Desc:%s\n",
                    t.getId(), t.getName(), t.getBrand(), t.getCategory().name(), t.getAgeGroup(),
                    t.getPrice().stripTrailingZeros().toPlainString(), t.getRating(),
                    t.getReviewCount(), t.getStockQuantity(), t.getMaterial(),
                    t.getSafetyCertification() != null ? t.getSafetyCertification() : "BIS IS-9873",
                    t.getDescription() != null ? t.getDescription() : ""));
        }

        if (!previousToys.isEmpty()) {
            sb.append("\n[PREVIOUSLY SHOWN TOYS IN CHAT]\n");
            for (int i = 0; i < previousToys.size(); i++) {
                Toy pt = previousToys.get(i);
                sb.append(String.format("#%d ID:%d | %s (₹%s)\n", i + 1, pt.getId(), pt.getName(), pt.getPrice().stripTrailingZeros().toPlainString()));
            }
        }

        if (!coupons.isEmpty()) {
            sb.append("\n[ACTIVE PROMO CODES]\n");
            for (Coupon cp : coupons) {
                sb.append(String.format("- Code: %s (%s %s off, min order ₹%s)\n",
                        cp.getCode(), cp.getDiscountValue().stripTrailingZeros().toPlainString(),
                        cp.getDiscountType().name(), cp.getMinOrderAmount().stripTrailingZeros().toPlainString()));
            }
        }

        if ((c.orderIntent || c.cancelOrderIntent) && !orders.isEmpty()) {
            sb.append("\n[CUSTOMER RECENT ORDERS]\n");
            for (Order o : orders) {
                sb.append(String.format("- Order %s | Status:%s | Payment:%s | Total:₹%s | City:%s\n",
                        o.getOrderNumber(), o.getStatus().name(), o.getPaymentStatus(),
                        o.getTotalAmount().stripTrailingZeros().toPlainString(), o.getShippingCity()));
            }
        }

        sb.append("\n[STORE POLICIES & CUSTOMER CARE]\n")
          .append("- Free Express Delivery on orders over ₹999; Free PlayWonder Gift Wrap & note inside Toy Box drawer.\n")
          .append("- 7-day returns; PENDING/CONFIRMED orders can be cancelled in My Orders with automatic stock restoration.\n")
          .append("- Toll-Free Care: 1800-103-7529 | WhatsApp: +91 98200 75291 | Email: care@playwonder.in\n")
          .append("- Stores (10 AM–9:30 PM): Bengaluru (+91 80 4123 7890), Mumbai (+91 22 4890 5511), Delhi (+91 11 4560 3322), Hyderabad (+91 40 4901 6644).");
        return sb.toString();
    }

    private String synthesizeLocalRagReply(String message, QueryCriteria c, List<Toy> toys,
                                           List<Toy> previousToys, List<Coupon> coupons,
                                           List<Order> orders, String taskSummary) {
        StringBuilder reply = new StringBuilder();
        String lower = message.toLowerCase(Locale.ROOT);

        if (hasText(taskSummary)) {
            reply.append("✅ ").append(taskSummary.trim().replace("\n", "\n✅ ")).append("\n\n");
        }

        if (c.compareIntent && toys.size() >= 2) {
            Toy a = toys.get(0);
            Toy b = toys.get(1);
            reply.append(String.format("**Quick Comparison:**\n• **#1 %s**: **₹%s** • ★ %.1f (%d reviews) • Age `%s` • %s\n• **#2 %s**: **₹%s** • ★ %.1f (%d reviews) • Age `%s` • %s\n",
                    a.getName(), a.getPrice().stripTrailingZeros().toPlainString(), a.getRating(), a.getReviewCount(), a.getAgeGroup(), a.getMaterial(),
                    b.getName(), b.getPrice().stripTrailingZeros().toPlainString(), b.getRating(), b.getReviewCount(), b.getAgeGroup(), b.getMaterial()));
            Toy betterValue = a.getPrice().compareTo(b.getPrice()) <= 0 ? a : b;
            reply.append(String.format("\n**Pick:** **%s** is the better budget choice, and you can say *\"add #1 to cart\"* or *\"save #2 to wishlist\"*!", betterValue.getName()));
            return reply.toString().trim();
        }

        if (c.detailsIntent && !toys.isEmpty()) {
            Toy t = pickReferencedToy(lower, toys, previousToys, c.cheapestSort);
            if (t != null) {
                reply.append(String.format("**%s** by **%s**\n• **Price:** ₹%s • **Age:** %s • **Safety:** %s\n• **Material:** %s • **Stock:** %d left • ★ %.1f (%d reviews)\n• **About:** %s\n\nSay *\"add this to cart\"* or *\"save to wishlist\"* anytime!",
                        t.getName(), t.getBrand(), t.getPrice().stripTrailingZeros().toPlainString(),
                        t.getAgeGroup(), t.getSafetyCertification() != null ? t.getSafetyCertification() : "BIS IS-9873",
                        t.getMaterial(), t.getStockQuantity(), t.getRating(), t.getReviewCount(),
                        t.getDescription() != null ? t.getDescription() : "Certified non-toxic playset."));
                return reply.toString().trim();
            }
        }

        if (c.orderIntent && !c.cancelOrderIntent) {
            if (orders.isEmpty()) {
                reply.append("You don't have any orders yet. Place one via **Toy Box** or **⚡ Buy** to track it on **My Orders & Reviews** (`/orders`).\n\n");
            } else {
                reply.append("Here are your latest orders:\n");
                for (Order o : orders) {
                    reply.append(String.format("• **%s** — Status: `%s` (%s) • Total: **₹%s**\n",
                            o.getOrderNumber(), o.getStatus().name(), o.getPaymentStatus(),
                            o.getTotalAmount().stripTrailingZeros().toPlainString()));
                }
                reply.append("Say *\"cancel my latest order\"* to cancel a pending order & restore stock.\n\n");
            }
        }

        if (c.couponIntent && !coupons.isEmpty()) {
            reply.append("Active promo codes for your **Toy Box**:\n");
            for (Coupon cp : coupons) {
                reply.append(String.format("• **%s** — %s%s off (Min order ₹%s)\n",
                        cp.getCode(),
                        cp.getDiscountType() == DiscountType.FIXED ? "₹" : "",
                        cp.getDiscountValue().stripTrailingZeros().toPlainString()
                                + (cp.getDiscountType() == DiscountType.PERCENTAGE ? "%" : ""),
                        cp.getMinOrderAmount().stripTrailingZeros().toPlainString()));
            }
            reply.append("\n");
        }

        if (c.storeOrPolicyIntent) {
            reply.append("**PlayWonder Care & Stores:**\n")
                 .append("• **Delivery & Gift Wrap:** Free Express Delivery over ₹999, plus free Gift Wrap inside **Toy Box**.\n")
                 .append("• **Help Desk:** Toll-Free `1800-103-7529` • WhatsApp `+91 98200 75291` • `care@playwonder.in`\n")
                 .append("• **Stores:** Bengaluru (`+91 80 4123 7890`), Mumbai (`+91 22 4890 5511`), Delhi (`+91 11 4560 3322`), Hyderabad (`+91 40 4901 6644`).\n\n");
        }

        if (reply.isEmpty() && !toys.isEmpty()) {
            reply.append("Here are the best matches from our 850+ toy catalog — you can ask me to **compare #1 and #2**, **add #1 to cart**, **filter the storefront**, or **connect a Hugging Face Space** via ⚙️ above:\n");
            for (int i = 0; i < Math.min(3, toys.size()); i++) {
                Toy t = toys.get(i);
                reply.append(String.format("• **#%d %s** (%s) — **₹%s** • ★ %.1f\n",
                        i + 1, t.getName(), t.getAgeGroup(),
                        t.getPrice().stripTrailingZeros().toPlainString(), t.getRating()));
            }
        }

        return reply.toString().trim();
    }

    private QueryCriteria parseCriteria(String msg) {
        String lower = msg.toLowerCase(Locale.ROOT);
        QueryCriteria c = new QueryCriteria();

        if (lower.contains("stem") || lower.contains("robot") || lower.contains("science") || lower.contains("coding") || lower.contains("educational")) {
            c.category = ToyCategory.STEM_ROBOTICS;
        } else if (lower.contains("block") || lower.contains("brick") || lower.contains("lego") || lower.contains("construct")) {
            c.category = ToyCategory.BUILDING_BLOCKS;
        } else if (lower.contains("plush") || lower.contains("teddy") || lower.contains("soft toy") || lower.contains("squish")) {
            c.category = ToyCategory.PLUSH;
        } else if (lower.contains("action") || lower.contains("figure") || lower.contains("superhero") || lower.contains("nerf") || lower.contains("batman") || lower.contains("marvel")) {
            c.category = ToyCategory.ACTION_FIGURES;
        } else if (lower.contains("board") || lower.contains("puzzle") || lower.contains("chess") || lower.contains("game") || lower.contains("rubik")) {
            c.category = ToyCategory.BOARD_GAMES;
        } else if (lower.contains("rc") || lower.contains("remote") || lower.contains("drone") || lower.contains("car") || lower.contains("hot wheels") || lower.contains("vehicle")) {
            c.category = ToyCategory.RC_VEHICLES;
        } else if (lower.contains("art") || lower.contains("craft") || lower.contains("paint") || lower.contains("clay") || lower.contains("play-doh")) {
            c.category = ToyCategory.ARTS_CRAFTS;
        } else if (lower.contains("doll") || lower.contains("barbie") || lower.contains("pretend") || lower.contains("kitchen")) {
            c.category = ToyCategory.DOLLS_PRETEND;
        } else if (lower.contains("outdoor") || lower.contains("sport") || lower.contains("scooter") || lower.contains("cricket")) {
            c.category = ToyCategory.OUTDOOR_SPORTS;
        } else if (lower.contains("baby") || lower.contains("toddler") || lower.contains("sensory") || lower.contains("infant")) {
            c.category = ToyCategory.BABY_SENSORY;
        }

        if (lower.contains("0-2") || lower.contains("0–2") || lower.contains("toddler") || lower.contains("infant")) {
            c.ageGroup = "0-2 Years";
        } else if (lower.contains("3-5") || lower.contains("3–5") || lower.contains("preschool")) {
            c.ageGroup = "3-5 Years";
        } else if (lower.contains("6-8") || lower.contains("6–8")) {
            c.ageGroup = "6-8 Years";
        } else if (lower.contains("9-12") || lower.contains("9–12")) {
            c.ageGroup = "9-12 Years";
        } else if (lower.contains("12+") || lower.contains("teen")) {
            c.ageGroup = "12+ Years";
        } else {
            Matcher m = AGE_NUMBER_PATTERN.matcher(lower);
            if (m.find()) {
                int age = Integer.parseInt(m.group(1));
                if (age <= 2) c.ageGroup = "0-2 Years";
                else if (age <= 5) c.ageGroup = "3-5 Years";
                else if (age <= 8) c.ageGroup = "6-8 Years";
                else if (age <= 12) c.ageGroup = "9-12 Years";
                else c.ageGroup = "12+ Years";
            }
        }

        Matcher bm = BETWEEN_PRICE_PATTERN.matcher(lower);
        if (bm.find()) {
            c.minPrice = new BigDecimal(bm.group(1).replace(",", ""));
            c.maxPrice = new BigDecimal(bm.group(2).replace(",", ""));
        } else {
            Matcher um = UNDER_PRICE_PATTERN.matcher(lower);
            if (um.find()) c.maxPrice = new BigDecimal(um.group(1).replace(",", ""));
            Matcher am = ABOVE_PRICE_PATTERN.matcher(lower);
            if (am.find()) c.minPrice = new BigDecimal(am.group(1).replace(",", ""));
        }

        for (String kw : KNOWN_KEYWORDS) {
            if (lower.contains(kw)) {
                c.keywordQuery = kw;
                break;
            }
        }

        c.cheapestSort = lower.contains("cheapest") || lower.contains("lowest price") || lower.contains("affordable");
        c.compareIntent = lower.contains("compare") || lower.contains("difference") || lower.contains("which is better");
        c.detailsIntent = lower.contains("tell me more") || lower.contains("details") || lower.contains("about #") || lower.contains("describe");
        c.addCartIntent = lower.contains("add") && (lower.contains("cart") || lower.contains("toy box") || lower.contains("box") || lower.contains("buy"));
        c.wishlistIntent = lower.contains("wishlist") || lower.contains("save") || lower.contains("like ");
        c.applyFilterIntent = lower.contains("filter") || lower.contains("show me") || lower.contains("on the page") || lower.contains("browse");
        c.cancelOrderIntent = lower.contains("cancel") && lower.contains("order");
        c.orderIntent = lower.contains("order") || lower.contains("track") || lower.contains("status");
        c.couponIntent = lower.contains("coupon") || lower.contains("promo") || lower.contains("discount") || lower.contains("offer") || lower.contains("code");
        c.storeOrPolicyIntent = lower.contains("store") || lower.contains("phone") || lower.contains("number")
                || lower.contains("care") || lower.contains("help") || lower.contains("gift")
                || lower.contains("delivery") || lower.contains("return") || lower.contains("shipping")
                || lower.contains("warranty") || lower.contains("bengaluru") || lower.contains("mumbai") || lower.contains("delhi");

        return c;
    }

    private boolean isSpaceConfigured(String url) {
        return hasText(url) && !url.contains("your-username");
    }

    private String normalizeBaseUrl(String url) {
        String trimmed = url.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    private boolean hasText(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private static class QueryCriteria {
        ToyCategory category;
        String ageGroup;
        BigDecimal minPrice;
        BigDecimal maxPrice;
        String keywordQuery;
        boolean cheapestSort;
        boolean compareIntent;
        boolean detailsIntent;
        boolean addCartIntent;
        boolean wishlistIntent;
        boolean applyFilterIntent;
        boolean cancelOrderIntent;
        boolean orderIntent;
        boolean couponIntent;
        boolean storeOrPolicyIntent;
    }
}
