package com.sheirenarnelia.finalexam;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Paint;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    public interface OnDiscountClickListener {
        void onDiscountClick(Product product);
    }

    private final List<Product> list;
    private final OnDiscountClickListener listener;
    private final NumberFormat rupiah = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));

    public ProductAdapter(List<Product> list, OnDiscountClickListener listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_product, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Product p = list.get(position);

        h.tvName.setText(p.name);
        h.tvType.setText("Type: " + p.type);
        h.tvQty.setText("Qty: " + p.quantity);
        h.tvNormalPrice.setText("Price: " + rupiah.format(p.price));

        if (p.imageBase64 != null && !p.imageBase64.isEmpty()) {
            try {
                byte[] bytes = Base64.decode(p.imageBase64, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                h.ivProduct.setImageBitmap(bmp);
            } catch (Exception e) {
                h.ivProduct.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            h.ivProduct.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        if (p.isDiscountActive()) {
            h.tvNormalPrice.setPaintFlags(h.tvNormalPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            h.tvDiscountPrice.setVisibility(View.VISIBLE);
            h.tvDiscountPrice.setText("Discount " + p.discountPercent + "%: " + rupiah.format(p.getFinalPrice()));
        } else {
            h.tvNormalPrice.setPaintFlags(h.tvNormalPrice.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            h.tvDiscountPrice.setVisibility(View.GONE);
        }

        if (p.discountPercent > 0 && p.discountDate != null && !p.discountDate.isEmpty()) {
            h.tvDiscountInfo.setVisibility(View.VISIBLE);
            h.tvDiscountInfo.setText("Discount " + p.discountPercent + "% valid on " + p.discountDate);
        } else {
            h.tvDiscountInfo.setVisibility(View.GONE);
        }

        h.btnSetDiscount.setOnClickListener(v -> listener.onDiscountClick(p));

        h.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), AddProductActivity.class);
            intent.putExtra("productId", p.id);
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivProduct;
        TextView tvName, tvType, tvQty, tvNormalPrice, tvDiscountPrice, tvDiscountInfo;
        Button btnSetDiscount;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivProduct = itemView.findViewById(R.id.ivProduct);
            tvName = itemView.findViewById(R.id.tvName);
            tvType = itemView.findViewById(R.id.tvType);
            tvQty = itemView.findViewById(R.id.tvQty);
            tvNormalPrice = itemView.findViewById(R.id.tvNormalPrice);
            tvDiscountPrice = itemView.findViewById(R.id.tvDiscountPrice);
            tvDiscountInfo = itemView.findViewById(R.id.tvDiscountInfo);
            btnSetDiscount = itemView.findViewById(R.id.btnSetDiscount);
        }
    }
}