// Drizzle schema for দিনলিপি.
//
// The diary library is stored exactly in the original app's own format:
// one `head` document ({ rev, lock, lang, theme, body }) plus one row per
// photo. When the user sets a PIN, `body` and each photo value are AES-GCM
// sealed in the browser before they reach the server, so Muse stores only
// ciphertext — the same encryption model as the original app, with the
// storage location moved from the device into Muse.
//
// Photo values are the app's own strings (a resized JPEG data URL, or an
// { iv, cipher } object when encrypted), kept as JSON text so backup
// export/import stays byte-compatible with the original app.

import { integer, sqliteTable, text } from "drizzle-orm/sqlite-core";

export const libraryHead = sqliteTable("library_head", {
  id: integer("id").primaryKey(),
  rev: text("rev").notNull(),
  headJson: text("head_json").notNull(),
  updatedAt: integer("updated_at", { mode: "timestamp_ms" })
    .notNull()
    .$defaultFn(() => new Date()),
});

export const libraryPhotos = sqliteTable("library_photos", {
  id: text("id").primaryKey(),
  valueJson: text("value_json").notNull(),
  updatedAt: integer("updated_at", { mode: "timestamp_ms" })
    .notNull()
    .$defaultFn(() => new Date()),
});
