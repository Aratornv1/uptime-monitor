package com.uptimemonitor.db;

/** One change of the database structure. */
record Migration(int version, String name, String sql) {
}
