package com.sheirenarnelia.finalexam;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {
    private final List<Product> productList = new ArrayList<>();
    private ProductAdapter adapter;
    private DatabaseReference productsRef;
    private Query productsQuery;
    private ValueEventListener productsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductAdapter(productList, this::showDiscountDialog);
        recyclerView.setAdapter(adapter);

        productsRef = FirebaseDatabase.getInstance().getReference("products");
        loadProducts();

        Button btnAdd = findViewById(R.id.btnAddProduct);
        Button btnLogout = findViewById(R.id.btnLogout);

        btnAdd.setOnClickListener(v -> startActivity(new Intent(this, AddProductActivity.class)));
        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    private void loadProducts() {
        String currentUid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        productsQuery = productsRef.orderByChild("ownerId").equalTo(currentUid);
        productsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                productList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Product p = ds.getValue(Product.class);
                    if (p != null) productList.add(p);
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };
        productsQuery.addValueEventListener(productsListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (productsQuery != null && productsListener != null) {
            productsQuery.removeEventListener(productsListener);
        }
    }

    private boolean isValidDate(String date) {
        if (date.isEmpty()) return true;
        if (date.length() != 10) return false;
        SimpleDateFormat sdf = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault());
        sdf.setLenient(false);
        try {
            sdf.parse(date);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    private void showDiscountDialog(Product product) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 20);

        EditText etPercent = new EditText(this);
        etPercent.setHint("Discount % (e.g. 10)");
        etPercent.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        if (product.discountPercent > 0) etPercent.setText(String.valueOf(product.discountPercent));

        EditText etDate = new EditText(this);
        etDate.setHint("Date dd-MM-yyyy (kosongkan jika tiap hari)");
        if (product.discountDate != null) etDate.setText(product.discountDate);

        layout.addView(etPercent);
        layout.addView(etDate);

        new AlertDialog.Builder(this)
                .setTitle("Set Discount: " + product.name)
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {
                    String percentStr = etPercent.getText().toString().trim();
                    String date = etDate.getText().toString().trim();

                    int percent = 0;
                    if (!percentStr.isEmpty()) {
                        try {
                            percent = Integer.parseInt(percentStr);
                        } catch (NumberFormatException e) {
                            Toast.makeText(this, "Diskon harus berupa angka", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    }
                    if (percent < 0 || percent > 100) {
                        Toast.makeText(this, "Diskon harus 0 - 100", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (!isValidDate(date)) {
                        Toast.makeText(this, "Format tanggal harus dd-MM-yyyy, contoh 12-12-2024", Toast.LENGTH_LONG).show();
                        return;
                    }

                    Map<String, Object> updates = new HashMap<>();
                    updates.put("discountPercent", percent);
                    updates.put("discountDate", date);

                    productsRef.child(product.id).updateChildren(updates)
                            .addOnSuccessListener(unused ->
                                    Toast.makeText(this, "Diskon disimpan!", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e ->                // [BARU]
                                    Toast.makeText(this, "Gagal: " + e.getMessage(), Toast.LENGTH_LONG).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}