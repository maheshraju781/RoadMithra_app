package com.SIMATS.roadapp.network;

public class AppConfig {

    // ──────────────────────────────────────────────
    //  Base URL Configuration
    // ──────────────────────────────────────────────
    
    // Set this to true if you are using an Android Emulator (AVD)
    // Set this to false if you are using a Physical Device (Real Phone)
    private static final boolean IS_EMULATOR = false; 

    // YOUR MACHINE'S IP (Stay on the SAME Wi-Fi as your PC!)
    // Current IP: 10.190.235.232
    private static final String MACHINE_IP = "10.190.235.232"; 

    private static final String IP_ADDRESS = IS_EMULATOR ? "10.0.2.2" : MACHINE_IP;
    public static final String BASE_URL = "http://" + IP_ADDRESS + "/road_backend/";

    // ──────────────────────────────────────────────
    //  Auth endpoints
    // ──────────────────────────────────────────────
    public static final String CUSTOMER_LOGIN     = BASE_URL + "auth/customer_login.php";
    public static final String VERIFY_OTP         = BASE_URL + "auth/verify_otp.php";
    public static final String ADMIN_LOGIN        = BASE_URL + "auth/admin_login.php";
    public static final String OWNER_LOGIN        = BASE_URL + "auth/owner_login.php";
    public static final String OWNER_REGISTER     = BASE_URL + "auth/owner_register.php";
    public static final String WORKER_LOGIN       = BASE_URL + "auth/worker_login.php";
    public static final String WORKER_REGISTER    = BASE_URL + "worker/worker_register.php";

    // ──────────────────────────────────────────────
    //  Customer endpoints
    // ──────────────────────────────────────────────
    public static final String GET_NEARBY_SHOPS       = BASE_URL + "customer/get_nearby_shops.php";
    public static final String GET_SERVICES           = BASE_URL + "customer/get_services.php";
    public static final String BOOK_SERVICE           = BASE_URL + "customer/book_service.php";
    public static final String BOOK_MECHANIC          = BASE_URL + "customer/book_mechanic_service.php";
    public static final String GET_PARTS              = BASE_URL + "customer/get_parts.php";
    public static final String GET_SHOP_PARTS         = BASE_URL + "customer/get_shop_parts.php";
    public static final String CART                   = BASE_URL + "customer/cart.php";
    public static final String PLACE_ORDER            = BASE_URL + "customer/place_order.php";
    public static final String PLACE_SPARE_ORDER      = BASE_URL + "customer/place_spare_parts_order.php";
    public static final String GET_ORDERS             = BASE_URL + "customer/get_orders.php";
    public static final String CUSTOMER_UPDATE_LOCATION = BASE_URL + "customer/update_location.php";
    public static final String TOWING_REQUEST         = BASE_URL + "customer/towing_request.php";
    public static final String GET_NEARBY_WORKERS     = BASE_URL + "customer/get_nearby_workers.php";
    public static final String BOOK_COMMON_PROBLEM    = BASE_URL + "customer/book_common_problem.php";
    public static final String CONFIRM_SERVICE_PAYMENT = BASE_URL + "customer/confirm_service_payment.php";

    // ──────────────────────────────────────────────
    //  Owner endpoints
    // ──────────────────────────────────────────────
    public static final String OWNER_API = BASE_URL + "owner/owner_api.php";

    // ──────────────────────────────────────────────
    //  Worker endpoints
    // ──────────────────────────────────────────────
    public static final String WORKER_API = BASE_URL + "worker/worker_api.php";

    // ──────────────────────────────────────────────
    //  Admin endpoints
    // ──────────────────────────────────────────────
    public static final String ADMIN_API = BASE_URL + "admin/admin_api.php";
    public static final String MEDIA_UPLOAD = BASE_URL + "upload_media.php";
}
