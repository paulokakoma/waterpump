create extension if not exists pgcrypto;

create table companies (
  id uuid primary key default gen_random_uuid(),
  name varchar(255) not null,
  trade_name varchar(255),
  tax_id varchar(100),
  address text,
  phone varchar(100),
  email varchar(255),
  settings_json text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table permissions (
  id uuid primary key default gen_random_uuid(),
  code varchar(150) not null unique,
  module varchar(100) not null,
  description text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table roles (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  code varchar(100) not null,
  name varchar(255) not null,
  description text,
  system_role boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(company_id, code)
);

create table role_permissions (
  role_id uuid not null references roles(id) on delete cascade,
  permission_id uuid not null references permissions(id) on delete cascade,
  primary key (role_id, permission_id)
);

create table app_users (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  username varchar(100) not null,
  full_name varchar(255) not null,
  email varchar(255),
  phone varchar(100),
  password_hash varchar(255) not null,
  active boolean not null default true,
  last_login_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(company_id, username)
);

create table user_roles (
  user_id uuid not null references app_users(id) on delete cascade,
  role_id uuid not null references roles(id) on delete cascade,
  primary key (user_id, role_id)
);

create table devices (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  code varchar(100) not null,
  name varchar(255) not null,
  device_type varchar(50) not null,
  fingerprint varchar(255),
  active boolean not null default true,
  last_seen_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(company_id, code)
);

create table audit_logs (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  user_id uuid references app_users(id),
  device_id uuid references devices(id),
  action varchar(150) not null,
  entity_type varchar(150) not null,
  entity_id uuid,
  occurred_at timestamptz not null default now(),
  before_data text,
  after_data text,
  metadata text
);

create table blocks (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  name varchar(255) not null,
  description text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(company_id, name)
);

create table residential_buildings (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  block_id uuid references blocks(id),
  name varchar(255) not null,
  type varchar(100),
  description text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table customers (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  name varchar(255) not null,
  phone varchar(100),
  whatsapp varchar(100),
  email varchar(255),
  tax_id varchar(100),
  active boolean not null default true,
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table customer_addresses (
  id uuid primary key default gen_random_uuid(),
  customer_id uuid not null references customers(id) on delete cascade,
  block_id uuid references blocks(id),
  building_id uuid references residential_buildings(id),
  apartment varchar(100),
  street varchar(255),
  reference text,
  latitude double precision,
  longitude double precision,
  primary_address boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table products (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  sku varchar(100) not null,
  name varchar(255) not null,
  description text,
  unit_price numeric(14,2) not null,
  active boolean not null default true,
  returnable_container boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table orders (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  customer_id uuid not null references customers(id),
  address_id uuid references customer_addresses(id),
  created_by uuid references app_users(id),
  status varchar(50) not null,
  source varchar(50) not null,
  total_amount numeric(14,2) not null default 0,
  scheduled_at timestamptz,
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table order_items (
  id uuid primary key default gen_random_uuid(),
  order_id uuid not null references orders(id) on delete cascade,
  product_id uuid not null references products(id),
  quantity integer not null,
  unit_price numeric(14,2) not null,
  line_total numeric(14,2) not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table sales (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  customer_id uuid references customers(id),
  order_id uuid references orders(id),
  created_by uuid references app_users(id),
  source varchar(50) not null,
  total_amount numeric(14,2) not null default 0,
  sold_at timestamptz not null,
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table sale_items (
  id uuid primary key default gen_random_uuid(),
  sale_id uuid not null references sales(id) on delete cascade,
  product_id uuid not null references products(id),
  quantity integer not null,
  unit_price numeric(14,2) not null,
  line_total numeric(14,2) not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table payments (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  sale_id uuid references sales(id),
  customer_id uuid references customers(id),
  received_by uuid references app_users(id),
  method varchar(50) not null,
  status varchar(50) not null,
  amount numeric(14,2) not null,
  paid_at timestamptz not null,
  reference varchar(255),
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table cash_registers (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  code varchar(100) not null,
  name varchar(255) not null,
  location varchar(255),
  active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(company_id, code)
);

create table cash_sessions (
  id uuid primary key default gen_random_uuid(),
  cash_register_id uuid not null references cash_registers(id),
  operator_id uuid not null references app_users(id),
  opened_by uuid references app_users(id),
  closed_by uuid references app_users(id),
  status varchar(50) not null,
  opened_at timestamptz not null,
  closed_at timestamptz,
  opening_amount numeric(14,2) not null,
  expected_amount numeric(14,2),
  counted_amount numeric(14,2),
  difference_amount numeric(14,2),
  closing_notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table cash_movements (
  id uuid primary key default gen_random_uuid(),
  session_id uuid not null references cash_sessions(id) on delete cascade,
  created_by uuid references app_users(id),
  type varchar(50) not null,
  amount numeric(14,2) not null,
  occurred_at timestamptz not null,
  reason text,
  reference_type varchar(100),
  reference_id uuid,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table cash_denominations (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  denomination_value numeric(14,2) not null,
  label varchar(100) not null,
  active boolean not null default true,
  sort_order integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table cash_count_lines (
  id uuid primary key default gen_random_uuid(),
  session_id uuid not null references cash_sessions(id) on delete cascade,
  denomination_id uuid not null references cash_denominations(id),
  count_type varchar(20) not null,
  quantity integer not null,
  line_total numeric(14,2) not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table production_batches (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  code varchar(100) not null,
  status varchar(50) not null,
  started_at timestamptz not null,
  completed_at timestamptz,
  produced_qty integer,
  rejected_qty integer,
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table inventory_movements (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  product_id uuid not null references products(id),
  created_by uuid references app_users(id),
  type varchar(50) not null,
  quantity integer not null,
  occurred_at timestamptz not null,
  reason text,
  reference_type varchar(100),
  reference_id varchar(100),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table containers (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  code varchar(100) not null unique,
  status varchar(50) not null,
  current_customer_id uuid references customers(id),
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table deliveries (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  order_id uuid references orders(id),
  driver_id uuid references app_users(id),
  status varchar(50) not null,
  scheduled_at timestamptz,
  delivered_at timestamptz,
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table expenses (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  created_by uuid references app_users(id),
  category varchar(100) not null,
  description text not null,
  amount numeric(14,2) not null,
  incurred_at timestamptz not null,
  payment_method varchar(50),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table whatsapp_messages (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  customer_id uuid references customers(id),
  phone varchar(100) not null,
  direction varchar(20) not null,
  body text not null,
  sent_at timestamptz not null,
  status varchar(50),
  external_id varchar(255),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table sync_events (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  device_id uuid references devices(id),
  user_id uuid references app_users(id),
  operation_id varchar(255) not null,
  operation_type varchar(150) not null,
  aggregate_type varchar(150) not null,
  aggregate_id varchar(255),
  occurred_at_local timestamptz not null,
  status varchar(50) not null,
  payload text,
  result_message text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(device_id, operation_id)
);

create index idx_orders_company on orders(company_id, created_at desc);
create index idx_sales_company on sales(company_id, sold_at desc);
create index idx_payments_company on payments(company_id, paid_at desc);
create index idx_cash_sessions_register on cash_sessions(cash_register_id, status);
create index idx_sync_status on sync_events(status);
