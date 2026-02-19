# SQL Migration Execution Guide

This guide explains the correct order to execute SQL migration scripts for the RoadMithra database.

## Fresh Installation (Clean Setup)

For a brand new installation, execute these scripts in order:

```bash
# 1. Create database and core schema (REQUIRED)
mysql -u root -p < road_backend/sql/1.schema.sql

# 2. Seed initial data (OPTIONAL - test data)
mysql -u root -p < road_backend/sql/2.seed_data.sql

# 3. Add enhanced booking tables (REQUIRED for mechanic assistance features)
mysql -u root -p < road_backend/sql/3.enhanced_booking_tables.sql

# 4. Seed spare parts listings (OPTIONAL - sample parts)
mysql -u root -p < road_backend/sql/5.seed_spare_parts.sql

# 5. Seed common problems (OPTIONAL - quick selection)
mysql -u root -p < road_backend/sql/6.seed_common_problems.sql

# 6. Update spare parts schema (OPTIONAL - if you ran step 4)
mysql -u root -p < road_backend/sql/7.update_spare_parts.sql
```

## Existing Installation (Migrations)

If you already have a RoadMithra database and just need to apply fixes:

```bash
# Fix workers table structure
mysql -u root -p < road_backend/sql/4.fix_workers_table.sql

# Update worker types to VARCHAR (if not already done)
mysql -u root -p < road_backend/sql/8.update_worker_types.sql

# Apply final worker registration fixes
mysql -u root -p < road_backend/sql/9.fix_worker_registration.sql
mysql -u root -p < road_backend/sql/10.final_fix_worker.sql
```

## Quick Setup (All-in-One)

```sql
-- Run via MySQL client or phpMyAdmin
SOURCE road_backend/sql/1.schema.sql;
SOURCE road_backend/sql/3.enhanced_booking_tables.sql;
SOURCE road_backend/sql/10.final_fix_worker.sql;
```

## Verification

After running the scripts, verify the setup:

```sql
USE roadmithra;

-- Check database exists and all tables are created
SHOW TABLES;

-- Verify workers table structure
DESCRIBE workers;

-- Check that shop_id is nullable
-- Check that type is VARCHAR(50)
-- Check that is_approved column exists

-- Verify mechanic_bookings table exists
DESCRIBE mechanic_bookings;
```

## Expected Output

After running all core scripts, you should have these tables:

1. `admin` - Admin users
2. `customers` - Customer accounts
3. `shop_owners` - Shop owner accounts
4. `workers` - Worker accounts (mechanics, delivery, etc.)
5. `services` - Services offered by shops
6. `spare_parts` - Spare parts inventory
7. `service_bookings` - Regular service bookings
8. `mechanic_bookings` - Mechanic assistance requests
9. `orders` - Spare parts orders
10. `order_items` - Order line items
11. `spare_parts_orders` - Enhanced spare parts orders
12. `spare_parts_order_items` - Enhanced order items
13. `cart` - Shopping cart
14. `towing_requests` - Towing service requests
15. `notifications` - Push notifications

## Troubleshooting

### Database name error
If you get "database not found" errors:
- Ensure `database.php` uses `roadmithra` (lowercase)
- All SQL scripts should have `USE roadmithra;`

### Worker registration fails
- Run `10.final_fix_worker.sql` to ensure all columns exist
- Verify `shop_id` allows NULL
- Verify `type` is VARCHAR(50), not ENUM

### Table already exists errors
- Safe to ignore if you're re-running scripts
- Or drop the database first: `DROP DATABASE IF EXISTS roadmithra;`

## Script Details

| Script | Purpose | Required |
|--------|---------|----------|
| 1.schema.sql | Core database and tables | ✅ Yes |
| 2.seed_data.sql | Test data | ❌ Optional |
| 3.enhanced_booking_tables.sql | Mechanic bookings | ✅ Yes |
| 4.fix_workers_table.sql | Migration for existing DB | ⚠️ If migrating |
| 5.seed_spare_parts.sql | Sample parts | ❌ Optional |
| 6.seed_common_problems.sql | Problem templates | ❌ Optional |
| 7.update_spare_parts.sql | Additional spare parts columns | ❌ Optional |
| 8.update_worker_types.sql | Migration for worker types | ⚠️ If migrating |
| 9.fix_worker_registration.sql | Registration fixes | ⚠️ If migrating |
| 10.final_fix_worker.sql | Final worker table fixes | ✅ Recommended |
