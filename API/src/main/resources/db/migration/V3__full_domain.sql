-- V3 full domain: safe/vault, transfer types, whatsapp callbacks, container/order delivery links
alter table cash_registers add column if not exists register_type varchar(30) not null default 'CASHIER'; -- CASHIER, SAFE, VAULT
alter table cash_registers add column if not exists device_id uuid references devices(id);
alter table cash_registers add column if not exists responsible_user_id uuid references app_users(id);

alter table cash_transfers add column if not exists transfer_type varchar(30) not null default 'TRANSFER';
alter table cash_transfers add column if not exists reference varchar(255);

alter table deliveries add column if not exists returned_containers integer not null default 0;
alter table deliveries add column if not exists damaged_containers integer not null default 0;

alter table whatsapp_messages add column if not exists template_name varchar(255);
alter table whatsapp_messages add column if not exists callback_payload text;
alter table whatsapp_messages add column if not exists last_callback_at timestamptz;

create index if not exists idx_cash_register_type on cash_registers(register_type);
create index if not exists idx_container_movements_delivery on container_movements(delivery_id);
