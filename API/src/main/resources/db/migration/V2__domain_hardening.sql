-- Domain hardening: stock balances, reservations, cash physical ops, sync versioning/conflicts, whatsapp integration

alter table products add column if not exists stock_quantity integer not null default 0;
alter table products add column if not exists reserved_quantity integer not null default 0;
alter table products add column if not exists min_stock_quantity integer not null default 0;

alter table inventory_movements add column if not exists balance_after integer;

create table if not exists stock_reservations (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  product_id uuid not null references products(id),
  order_id uuid references orders(id),
  quantity integer not null,
  status varchar(30) not null,
  reason text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists idx_stock_res_product on stock_reservations(product_id, status);

alter table cash_sessions add column if not exists reconciliation_status varchar(30) not null default 'PENDING';
alter table cash_sessions add column if not exists approved_by uuid references app_users(id);
alter table cash_sessions add column if not exists approved_at timestamptz;
alter table cash_sessions add column if not exists approval_notes text;
alter table cash_sessions add column if not exists device_id uuid references devices(id);

create table if not exists cash_transfers (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  from_session_id uuid references cash_sessions(id),
  to_session_id uuid references cash_sessions(id),
  amount numeric(14,2) not null,
  status varchar(30) not null,
  reason text,
  created_by uuid references app_users(id),
  approved_by uuid references app_users(id),
  occurred_at timestamptz not null,
  approved_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table sync_events add column if not exists version bigint not null default 1;
alter table sync_events add column if not exists conflict_reason text;
alter table sync_events add column if not exists applied_at timestamptz;

alter table whatsapp_messages add column if not exists provider_message_id varchar(255);
alter table whatsapp_messages add column if not exists raw_payload text;
alter table whatsapp_messages add column if not exists error_message text;

create index if not exists idx_whatsapp_external on whatsapp_messages(external_id);
create index if not exists idx_audit_company_occurred on audit_logs(company_id, occurred_at desc);


create table if not exists container_movements (
  id uuid primary key default gen_random_uuid(),
  company_id uuid not null references companies(id),
  container_id uuid not null references containers(id),
  customer_id uuid references customers(id),
  order_id uuid references orders(id),
  delivery_id uuid references deliveries(id),
  status varchar(50) not null,
  occurred_at timestamptz not null,
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists idx_container_mov_container on container_movements(container_id, occurred_at desc);
