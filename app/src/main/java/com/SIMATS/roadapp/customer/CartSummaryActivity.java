package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.SIMATS.roadapp.R;
import com.bumptech.glide.Glide;
import org.json.JSONObject;
import java.util.List;

public class CartSummaryActivity extends AppCompatActivity {
    private RecyclerView rvCartItems;
    private TextView tvSubtotal, tvTotal, tvEmptyCart;
    private View cardSummary;
    private CartAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart_summary);

        rvCartItems = findViewById(R.id.rvCartItems);
        tvSubtotal = findViewById(R.id.tvSubtotal);
        tvTotal = findViewById(R.id.tvTotal);
        tvEmptyCart = findViewById(R.id.tvEmptyCart);
        cardSummary = findViewById(R.id.cardSummary);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnProceedToPay).setOnClickListener(v -> {
            if (CartManager.getInstance().getCount() > 0) {
                Intent intent = new Intent(this, PaymentMethodActivity.class);
                intent.putExtra("latitude", getIntent().getDoubleExtra("latitude", 0));
                intent.putExtra("longitude", getIntent().getDoubleExtra("longitude", 0));
                intent.putExtra("address", getIntent().getStringExtra("address"));
                startActivity(intent);
            }
        });

        rvCartItems.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CartAdapter();
        rvCartItems.setAdapter(adapter);

        updateSummary();
    }

    private void updateSummary() {
        int count = CartManager.getInstance().getCount();
        if (count == 0) {
            tvEmptyCart.setVisibility(View.VISIBLE);
            cardSummary.setVisibility(View.GONE);
        } else {
            tvEmptyCart.setVisibility(View.GONE);
            cardSummary.setVisibility(View.VISIBLE);
            double subtotal = CartManager.getInstance().getTotalAmount();
            tvSubtotal.setText("₹" + (int)subtotal);
            tvTotal.setText("₹" + (int)(subtotal + 50)); // Including 50 delivery fee
        }
    }

    class CartAdapter extends RecyclerView.Adapter<CartAdapter.VH> {
        List<JSONObject> items = CartManager.getInstance().getItems();

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart_enhanced, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject item = items.get(position);
                int id = item.getInt("id");
                h.tvName.setText(item.getString("name"));
                h.tvShopName.setText(item.optString("shop_name", "Spare Shop"));
                int qty = item.getInt("quantity");
                h.tvQty.setText(String.valueOf(qty));
                h.tvPrice.setText("₹" + (int)(item.getDouble("price") * qty));

                String imgUrl = item.optString("image_url", "");
                if (!imgUrl.isEmpty()) {
                    Glide.with(h.itemView.getContext())
                            .load(imgUrl)
                            .placeholder(R.drawable.ic_car)
                            .into(h.ivImage);
                }

                h.btnPlus.setOnClickListener(v -> {
                    CartManager.getInstance().updateQuantity(id, qty + 1);
                    items = CartManager.getInstance().getItems();
                    notifyDataSetChanged();
                    updateSummary();
                });

                h.btnMinus.setOnClickListener(v -> {
                    if (qty > 1) {
                        CartManager.getInstance().updateQuantity(id, qty - 1);
                        items = CartManager.getInstance().getItems();
                        notifyDataSetChanged();
                        updateSummary();
                    }
                });

                h.btnRemove.setOnClickListener(v -> {
                    CartManager.getInstance().removeItem(id);
                    items = CartManager.getInstance().getItems();
                    notifyDataSetChanged();
                    updateSummary();
                });

            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvShopName, tvPrice, tvQty;
            ImageView ivImage, btnPlus, btnMinus, btnRemove;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvItemName);
                tvShopName = v.findViewById(R.id.tvShopName);
                tvPrice = v.findViewById(R.id.tvItemPrice);
                tvQty = v.findViewById(R.id.tvQuantity);
                ivImage = v.findViewById(R.id.ivItemImage);
                btnPlus = v.findViewById(R.id.btnPlus);
                btnMinus = v.findViewById(R.id.btnMinus);
                btnRemove = v.findViewById(R.id.btnRemove);
            }
        }
    }
}
