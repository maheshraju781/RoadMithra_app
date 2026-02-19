package com.SIMATS.roadapp.customer;

import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CartManager {
    private static CartManager instance;
    private Map<Integer, JSONObject> items = new HashMap<>();

    private CartManager() {}

    public static synchronized CartManager getInstance() {
        if (instance == null) {
            instance = new CartManager();
        }
        return instance;
    }

    public void addItem(JSONObject part) {
        try {
            int id = part.getInt("id");
            if (items.containsKey(id)) {
                JSONObject item = items.get(id);
                item.put("quantity", item.optInt("quantity", 1) + 1);
            } else {
                part.put("quantity", 1);
                items.put(id, part);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public void removeItem(int partId) {
        items.remove(partId);
    }

    public void updateQuantity(int partId, int quantity) {
        if (items.containsKey(partId)) {
            try {
                if (quantity <= 0) {
                    items.remove(partId);
                } else {
                    items.get(partId).put("quantity", quantity);
                }
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

    public List<JSONObject> getItems() {
        return new ArrayList<>(items.values());
    }

    public int getCount() {
        int count = 0;
        for (JSONObject item : items.values()) {
            count += item.optInt("quantity", 1);
        }
        return count;
    }

    public double getTotalAmount() {
        double total = 0;
        for (JSONObject item : items.values()) {
            total += item.optDouble("price", 0) * item.optInt("quantity", 1);
        }
        return total;
    }

    public void clear() {
        items.clear();
    }
}
