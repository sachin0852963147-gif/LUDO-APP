-- Ludo Royale Platform Unified Relational Database Schema
-- Strict No-Bonus Policy: wallets.balance_paise and wallets.bonus_granted_paise always start at 0.

CREATE TABLE users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    phone TEXT NOT NULL UNIQUE,
    email TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    is_blocked INTEGER NOT NULL DEFAULT 0,
    created_at INTEGER NOT NULL
);

CREATE TABLE wallets (
    user_id INTEGER PRIMARY KEY,
    balance_paise INTEGER NOT NULL DEFAULT 0 CHECK (balance_paise >= 0),
    total_deposited_paise INTEGER NOT NULL DEFAULT 0,
    total_withdrawn_paise INTEGER NOT NULL DEFAULT 0,
    total_winnings_paise INTEGER NOT NULL DEFAULT 0,
    bonus_granted_paise INTEGER NOT NULL DEFAULT 0 CHECK (bonus_granted_paise = 0),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE upi_settings (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    upi_id TEXT NOT NULL,
    merchant_name TEXT NOT NULL,
    is_active INTEGER NOT NULL DEFAULT 1,
    updated_by_admin_id INTEGER,
    updated_at INTEGER NOT NULL
);

CREATE TABLE deposits (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    amount_paise INTEGER NOT NULL CHECK (amount_paise > 0),
    upi_id_used TEXT NOT NULL,
    utr_number TEXT NOT NULL UNIQUE,
    status TEXT NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    admin_note TEXT NOT NULL DEFAULT '',
    reviewed_by_admin_id INTEGER,
    created_at INTEGER NOT NULL,
    reviewed_at INTEGER,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE withdrawals (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    amount_paise INTEGER NOT NULL CHECK (amount_paise > 0),
    payout_method TEXT NOT NULL CHECK (payout_method IN ('UPI', 'BANK')),
    payout_destination TEXT NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    admin_note TEXT NOT NULL DEFAULT '',
    reviewed_by_admin_id INTEGER,
    created_at INTEGER NOT NULL,
    reviewed_at INTEGER,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE transactions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL,
    type TEXT NOT NULL CHECK (type IN ('DEPOSIT_CREDIT', 'WITHDRAWAL_DEBIT', 'WITHDRAWAL_REFUND', 'MATCH_ENTRY_DEBIT', 'MATCH_WIN_CREDIT')),
    amount_paise INTEGER NOT NULL,
    balance_after_paise INTEGER NOT NULL,
    reference_id TEXT NOT NULL,
    description TEXT NOT NULL,
    created_at INTEGER NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE matches (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    table_name TEXT NOT NULL,
    mode TEXT NOT NULL,
    entry_fee_paise INTEGER NOT NULL,
    prize_pool_paise INTEGER NOT NULL,
    player_user_id INTEGER NOT NULL,
    opponent_name TEXT NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('IN_PROGRESS', 'WON', 'LOST', 'CANCELLED')),
    winner_label TEXT NOT NULL DEFAULT '',
    turns_played INTEGER NOT NULL DEFAULT 0,
    started_at INTEGER NOT NULL,
    finished_at INTEGER,
    FOREIGN KEY (player_user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE admins (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    username_or_email TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    role TEXT NOT NULL CHECK (role IN ('SUPER_ADMIN', 'SUB_ADMIN')),
    is_active INTEGER NOT NULL DEFAULT 1,
    created_by_admin_id INTEGER,
    created_at INTEGER NOT NULL
);

CREATE TABLE admin_permissions (
    admin_id INTEGER PRIMARY KEY,
    manage_upi_settings INTEGER NOT NULL DEFAULT 0,
    manage_deposits INTEGER NOT NULL DEFAULT 0,
    manage_withdrawals INTEGER NOT NULL DEFAULT 0,
    manage_users INTEGER NOT NULL DEFAULT 0,
    view_reports_and_matches INTEGER NOT NULL DEFAULT 0,
    manage_admins INTEGER NOT NULL DEFAULT 0,
    FOREIGN KEY (admin_id) REFERENCES admins(id) ON DELETE CASCADE
);
