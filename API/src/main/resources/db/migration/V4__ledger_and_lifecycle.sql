-- Cash ledger for safe/vault/reconciliation traceability
create table if not exists cash_ledger_entries (
  id uuid primary key,
  created_at timestamptz not null,
  updated_at timestamptz not null,
  company_id uuid not null references companies(id),
  session_id uuid references cash_sessions(id),
  register_id uuid references cash_registers(id),
  movement_id uuid references cash_movements(id),
  transfer_id uuid references cash_transfers(id),
  entry_type varchar(40) not null,
  amount numeric(14,2) not null,
  balance_after numeric(14,2),
  occurred_at timestamptz not null,
  description varchar(500),
  reference_type varchar(100),
  reference_id varchar(255),
  actor_user_id uuid references app_users(id)
);
create index if not exists idx_cash_ledger_company_occurred on cash_ledger_entries(company_id, occurred_at desc);
create index if not exists idx_cash_ledger_register on cash_ledger_entries(register_id, occurred_at desc);
create index if not exists idx_cash_ledger_session on cash_ledger_entries(session_id, occurred_at desc);

-- Container lifecycle hardening
alter table containers add column if not exists last_movement_at timestamptz;
alter table containers add column if not exists damaged_at timestamptz;
alter table containers add column if not exists lost_at timestamptz;
