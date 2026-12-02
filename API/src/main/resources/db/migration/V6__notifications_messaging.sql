create table if not exists notifications (
  id uuid primary key,
  created_at timestamptz not null,
  updated_at timestamptz not null,
  company_id uuid not null references companies(id),
  user_id uuid references app_users(id),
  customer_id uuid references customers(id),
  type varchar(60) not null,
  channel varchar(30) not null, -- IN_APP, WHATSAPP, SYSTEM
  title varchar(200) not null,
  body text,
  status varchar(30) not null, -- UNREAD, READ, SENT, FAILED
  reference_type varchar(60),
  reference_id varchar(255),
  metadata_json text,
  read_at timestamptz
);
create index if not exists idx_notifications_company_created on notifications(company_id, created_at desc);
create index if not exists idx_notifications_user_status on notifications(user_id, status, created_at desc);

create table if not exists message_outbox (
  id uuid primary key,
  created_at timestamptz not null,
  updated_at timestamptz not null,
  company_id uuid not null references companies(id),
  channel varchar(30) not null, -- WHATSAPP
  recipient varchar(120) not null,
  template_name varchar(120),
  payload_json text not null,
  status varchar(30) not null, -- PENDING, SENT, FAILED, DEAD
  attempts int not null default 0,
  next_attempt_at timestamptz,
  last_error text,
  reference_type varchar(60),
  reference_id varchar(255)
);
create index if not exists idx_outbox_status_next on message_outbox(status, next_attempt_at);
