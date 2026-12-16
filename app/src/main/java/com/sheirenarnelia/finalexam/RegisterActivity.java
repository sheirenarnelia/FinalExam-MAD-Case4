package com.sheirenarnelia.finalexam;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;
import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {
    private EditText etOwnerName, etShopName, etEmail, etPassword;
    private Button btnRegister;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        etOwnerName = findViewById(R.id.etOwnerName);
        etShopName = findViewById(R.id.etShopName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);

        btnRegister.setOnClickListener(v -> {
            String ownerName = etOwnerName.getText().toString().trim();
            String shopName = etShopName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (ownerName.isEmpty() || shopName.isEmpty() || email.isEmpty() || password.length() < 6) {
                Toast.makeText(this, "Lengkapi data (password min 6 karakter)", Toast.LENGTH_SHORT).show();
                return;
            }

            btnRegister.setEnabled(false);
            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener(authResult -> {
                        String uid = authResult.getUser().getUid();
                        Map<String, Object> userMap = new HashMap<>();
                        userMap.put("ownerName", ownerName);
                        userMap.put("shopName", shopName);
                        userMap.put("email", email);

                        FirebaseDatabase.getInstance().getReference("users")
                                .child(uid).setValue(userMap)
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Register berhasil!", Toast.LENGTH_SHORT).show();
                                    Intent intent = new Intent(this, MainActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                })
                                .addOnFailureListener(e -> {
                                    btnRegister.setEnabled(true);
                                    Toast.makeText(this, "Gagal simpan data toko: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                });
                    })
                    .addOnFailureListener(e -> {
                        btnRegister.setEnabled(true);
                        Toast.makeText(this, "Gagal: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        });
    }
}