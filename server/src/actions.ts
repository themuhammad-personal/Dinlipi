// Actions for দিনলিপি.
//
// The original app kept its whole library in the browser (IndexedDB /
// localStorage). Here the same library document is saved in Muse instead:
// `loadLibrary` returns the stored head + photos when the diary opens, and
// `saveLibrary` writes the head plus only the photos that changed, guarded
// by the revision the client based its edit on (the original app's own
// optimistic-concurrency check, so two open copies cannot silently
// overwrite each other).
//
// With a PIN set, the head body and photo values arrive already AES-GCM
// sealed by the browser; the server stores them opaquely.

import { defineAction, z, type ActionsModule } from "@hatch/space-sdk";
import { eq } from "drizzle-orm";
import type { BatchItem } from "drizzle-orm/batch";
import * as schema from "./schema";

// A sealed value from the app's WebCrypto layer: { iv, cipher } base64.
const sealed = z.looseObject({
  iv: z.string().max(1_000),
  cipher: z.string().max(100_000_000),
});

// PIN lock policy stored beside the head so the lock screen can render
// before anything is decrypted: { salt, iterations, extra, algorithm }.
const lockPolicy = z.looseObject({
  salt: z.string().max(1_000),
  iterations: z.number().int().positive(),
  extra: z.boolean(),
  algorithm: z.string().max(200),
});

const headSchema = z.looseObject({
  rev: z.string().min(1).max(200),
  lock: lockPolicy.nullable(),
  lang: z.string().max(20),
  theme: z.string().max(20),
  // Plain: JSON string of the library. Locked: sealed ciphertext.
  body: z.union([z.string().max(100_000_000), sealed]),
});

// Plain: resized JPEG/PNG/WebP data URL. Locked: sealed ciphertext.
const photoValue = z.union([z.string().max(20_000_000), sealed]);

const photoId = z.string().min(1).max(200);

export const Actions = {
  loadLibrary: defineAction({
    description:
      "Loads the saved দিনলিপি library (head document and photos) from Muse when the diary opens; head is null before the first save.",
    request: z.object({}),
    response: z.object({
      head: headSchema.nullable(),
      photos: z.record(photoId, photoValue),
    }),
    async handler(ctx) {
      const db = ctx.db<typeof schema>();
      const [headRow] = await db
        .select()
        .from(schema.libraryHead)
        .where(eq(schema.libraryHead.id, 1))
        .limit(1);
      const photoRows = await db.select().from(schema.libraryPhotos);
      const photos: Record<string, z.infer<typeof photoValue>> = {};
      for (const row of photoRows) {
        photos[row.id] = JSON.parse(row.valueJson) as z.infer<typeof photoValue>;
      }
      return {
        head: headRow
          ? (JSON.parse(headRow.headJson) as z.infer<typeof headSchema>)
          : null,
        photos,
      };
    },
  }),

  saveLibrary: defineAction({
    description:
      "Saves the দিনলিপি library head and changed photos into Muse, refusing the write when another open copy saved first (error: changed).",
    request: z.object({
      head: headSchema,
      photos: z.record(photoId, photoValue),
      deleted: z.array(photoId).max(10_000),
      baseRev: z.string().max(200),
    }),
    response: z.object({
      ok: z.boolean(),
      error: z.string().nullable(),
    }),
    async handler(ctx, args) {
      const db = ctx.db<typeof schema>();
      const [current] = await db
        .select({ rev: schema.libraryHead.rev })
        .from(schema.libraryHead)
        .where(eq(schema.libraryHead.id, 1))
        .limit(1);
      if ((current?.rev ?? "") !== args.baseRev) {
        return { ok: false, error: "changed" };
      }
      const now = new Date();
      const statements: BatchItem<"sqlite">[] = [
        db
          .insert(schema.libraryHead)
          .values({
            id: 1,
            rev: args.head.rev,
            headJson: JSON.stringify(args.head),
            updatedAt: now,
          })
          .onConflictDoUpdate({
            target: schema.libraryHead.id,
            set: {
              rev: args.head.rev,
              headJson: JSON.stringify(args.head),
              updatedAt: now,
            },
          }),
      ];
      for (const [id, value] of Object.entries(args.photos)) {
        statements.push(
          db
            .insert(schema.libraryPhotos)
            .values({ id, valueJson: JSON.stringify(value), updatedAt: now })
            .onConflictDoUpdate({
              target: schema.libraryPhotos.id,
              set: { valueJson: JSON.stringify(value), updatedAt: now },
            }),
        );
      }
      for (const id of args.deleted) {
        statements.push(
          db.delete(schema.libraryPhotos).where(eq(schema.libraryPhotos.id, id)),
        );
      }
      const [first, ...rest] = statements;
      if (first) await db.batch([first, ...rest]);
      return { ok: true, error: null };
    },
  }),
} satisfies ActionsModule;
