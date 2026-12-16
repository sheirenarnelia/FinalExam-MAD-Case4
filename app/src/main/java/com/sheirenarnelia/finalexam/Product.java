package com.sheirenarnelia.finalexam;

import com.google.firebase.database.Exclude;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Product {
    public String id;
    public String ownerId;
    public String name;
    public int quantity;
    public double price;
    public String type;
    public String imageBase64;
    public int discountPercent = 0;      // [BARU] 0 = tidak ada diskon
    public String discountDate = "";     // [BARU] format dd-MM-yyyy, kosong = berlaku tiap hari

    public Product() { }                 // [WAJIB] untuk Firebase

    public Product(String id, String ownerId, String name, int quantity,
                   double price, String type, String imageBase64) {
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
        this.quantity = quantity;
        this.price = price;
        this.type = type;
        this.imageBase64 = imageBase64;
    }

    @Exclude
    public boolean isDiscountActive() {
        if (discountPercent <= 0) return false;
        if (discountDate == null || discountDate.isEmpty()) return true;
        String today = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(new Date());
        return today.equals(discountDate);
    }

    @Exclude
    public double getFinalPrice() {
        return isDiscountActive() ? price - (price * discountPercent / 100.0) : price;
    }
}