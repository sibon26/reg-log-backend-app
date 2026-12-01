package com.auth.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public class DashboardStatsDTO {
    private BigDecimal totalRevenue;
    private long totalOrders;
    private long totalCustomers;
    private long totalToys;
    private long lowStockCount;
    private List<ToyDTO> lowStockToys;
    private List<OrderDTO> recentOrders;
    private List<RevenuePoint> revenueChart;

    public static class RevenuePoint {
        private String label;
        private BigDecimal revenue;
        private long orders;

        public RevenuePoint() {}
        public RevenuePoint(String label, BigDecimal revenue, long orders) {
            this.label = label;
            this.revenue = revenue;
            this.orders = orders;
        }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public BigDecimal getRevenue() { return revenue; }
        public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }
        public long getOrders() { return orders; }
        public void setOrders(long orders) { this.orders = orders; }
    }

    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(BigDecimal totalRevenue) { this.totalRevenue = totalRevenue; }

    public long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }

    public long getTotalCustomers() { return totalCustomers; }
    public void setTotalCustomers(long totalCustomers) { this.totalCustomers = totalCustomers; }

    public long getTotalToys() { return totalToys; }
    public void setTotalToys(long totalToys) { this.totalToys = totalToys; }

    public long getLowStockCount() { return lowStockCount; }
    public void setLowStockCount(long lowStockCount) { this.lowStockCount = lowStockCount; }

    public List<ToyDTO> getLowStockToys() { return lowStockToys; }
    public void setLowStockToys(List<ToyDTO> lowStockToys) { this.lowStockToys = lowStockToys; }

    public List<OrderDTO> getRecentOrders() { return recentOrders; }
    public void setRecentOrders(List<OrderDTO> recentOrders) { this.recentOrders = recentOrders; }

    public List<RevenuePoint> getRevenueChart() { return revenueChart; }
    public void setRevenueChart(List<RevenuePoint> revenueChart) { this.revenueChart = revenueChart; }
}
