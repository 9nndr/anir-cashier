package com.anir.cashier;

public final class Model {
    private Model() {}

    public static class Product {
        public long id;
        public String name = "";
        public String barcode = "";
        public long price;
        public long cost;
        public int stock;
        public String unit = "قطعة";
        public String category = "عام";
        public boolean tracked = true;

        public boolean lowStock(int threshold) {
            return tracked && stock <= threshold;
        }
    }

    public static class Line {
        public long productId;
        public String name = "";
        public long price;
        public long cost;
        public long discount;
        public int qty = 1;

        public Line() {}

        public Line(long productId, String name, long price, int qty) {
            this.productId = productId;
            this.name = name;
            this.price = price;
            this.qty = qty;
        }

        public long total() {
            return price * qty - discount;
        }
    }

    public static class Sale {
        public long id;
        public long ts;
        public String cashier = "";
        public String kind = "sale";
        public long subtotal;
        public long discount;
        public long tax;
        public int demoCount;
        public long total;
        public String tender = "cash";
        public long paid;
        public long change;
        public String status = "completed";
        public long refSale;
        public String note = "";
        public long shiftId;
        public boolean demo;
    }

    public static class Shift {
        public long id;
        public long openedAt;
        public long closedAt;
        public long openingCash;
        public long countedCash;
        public String cashier = "";
        public String status = "open";
    }

    public static class Totals {
        public int salesCount;
        public long salesTotal;
        public long cashTotal;
        public long cardTotal;
        public int refundCount;
        public long refundTotal;
        public long cashRefund;
        public long discount;
        public long tax;
        public int demoCount;

        public long net() {
            return salesTotal + refundTotal;
        }

        public long expectedCash(long opening) {
            return opening + cashTotal + cashRefund;
        }
    }

    public static class Top {
        public String name = "";
        public int qty;
        public long total;
    }
}
