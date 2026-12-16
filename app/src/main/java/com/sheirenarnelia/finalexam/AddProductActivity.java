package com.sheirenarnelia.finalexam;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class AddProductActivity extends AppCompatActivity {
    private EditText etName, etQuantity, etPrice, etType;
    private ImageView ivPreview;
    private Button btnSave;
    private String imageBase64 = "";
    private String editingId = null; // [NEW] null = add mode, not null = edit mode

    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    String encoded = encodeImageToBase64(uri);
                    if (encoded.isEmpty()) {
                        Toast.makeText(this, "Failed to read image", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    ivPreview.setImageURI(uri);
                    imageBase64 = encoded;
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_product);

        etName = findViewById(R.id.etName);
        etQuantity = findViewById(R.id.etQuantity);
        etPrice = findViewById(R.id.etPrice);
        etType = findViewById(R.id.etType);
        ivPreview = findViewById(R.id.ivPreview);
        Button btnChooseImage = findViewById(R.id.btnChooseImage);
        btnSave = findViewById(R.id.btnSave);

        btnChooseImage.setOnClickListener(v -> imagePicker.launch("image/*"));
        btnSave.setOnClickListener(v -> saveProduct());

        // [NEW] edit mode
        editingId = getIntent().getStringExtra("productId");
        if (editingId != null) {
            btnSave.setText("Update Product");
            loadProduct();
        }
    }

    // [NEW] fill the form with the existing product
    private void loadProduct() {
        FirebaseDatabase.getInstance().getReference("products").child(editingId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Product p = snapshot.getValue(Product.class);
                        if (p == null) return;
                        etName.setText(p.name);
                        etQuantity.setText(String.valueOf(p.quantity));
                        etPrice.setText(String.valueOf(p.price));
                        etType.setText(p.type);
                        imageBase64 = p.imageBase64 == null ? "" : p.imageBase64;
                        if (!imageBase64.isEmpty()) {
                            byte[] bytes = Base64.decode(imageBase64, Base64.DEFAULT);
                            Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                            ivPreview.setImageBitmap(bmp);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(AddProductActivity.this, "Failed: " + error.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveProduct() {
        String name = etName.getText().toString().trim();
        String qtyStr = etQuantity.getText().toString().trim();
        String priceStr = etPrice.getText().toString().trim();
        String type = etType.getText().toString().trim();

        if (name.isEmpty() || qtyStr.isEmpty() || priceStr.isEmpty() || type.isEmpty() || imageBase64.isEmpty()) {
            Toast.makeText(this, "All fields and an image are required!", Toast.LENGTH_SHORT).show();
            return;
        }

        int quantity;
        double price;
        try {
            quantity = Integer.parseInt(qtyStr);
            price = Double.parseDouble(priceStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Quantity and price must be numbers", Toast.LENGTH_SHORT).show();
            return;
        }

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Session expired, please log in again", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("products");
        btnSave.setEnabled(false);

        if (editingId != null) {
            // [NEW] update only these fields, so the discount stays untouched
            Map<String, Object> updates = new HashMap<>();
            updates.put("name", name);
            updates.put("quantity", quantity);
            updates.put("price", price);
            updates.put("type", type);
            updates.put("imageBase64", imageBase64);

            ref.child(editingId).updateChildren(updates)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Product updated!", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        btnSave.setEnabled(true);
                        Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
            return;
        }

        String productId = ref.push().getKey();
        String ownerId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        Product product = new Product(productId, ownerId, name, quantity, price, type, imageBase64);

        ref.child(productId).setValue(product)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Product added!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnSave.setEnabled(true);
                    Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private String encodeImageToBase64(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 4;
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream, null, options);
            if (inputStream != null) inputStream.close();
            if (bitmap == null) return "";

            Bitmap resized = Bitmap.createScaledBitmap(bitmap, 300, 300, true);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            resized.compress(Bitmap.CompressFormat.JPEG, 70, baos);
            return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) {
            return "";
        }
    }
}