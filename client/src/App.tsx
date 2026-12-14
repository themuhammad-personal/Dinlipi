// দিনলিপি — the user's original diary app, design unchanged, with its
// storage moved into Muse.
//
// The original frontend lives in ./dinlipi/original.js + original.css,
// reused verbatim from the uploaded app (see the header there for the only
// edits). This component does just two things: hand the app a store backed
// by this Space's server actions (window.__dinlipiStore, which the app's
// storage module calls), then load the app into #root exactly as the
// original index.html did.

import { useEffect, useState } from "react";
import { setFailureNoticeText } from "@hatch/space-sdk/client";
import { api, type ApiRequest, type ApiResponse } from "./api";
import "./dinlipi/original.css";

type Library = ApiResponse<typeof api, "loadLibrary">;
type SaveArgs = ApiRequest<typeof api, "saveLibrary">;
type SaveResult = ApiResponse<typeof api, "saveLibrary">;

declare global {
  interface Window {
    __dinlipiStore?: {
      load: () => Promise<Library>;
      save: (args: SaveArgs) => Promise<SaveResult>;
    };
  }
}

setFailureNoticeText(() => "সেভ হয়নি। আবার চেষ্টা করুন।");

let started = false;

export function App() {
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    if (started) return;
    started = true;
    window.__dinlipiStore = {
      load: () => api.loadLibrary({}),
      save: async (args) => {
        const result = await api.saveLibrary(args);
        // Two copies opened at once on a brand-new diary both try the first
        // save from an empty base; the second would otherwise show the
        // app's "changed in another tab" warning before anything was
        // written. If what is stored is still an empty diary, adopt its
        // revision and save over it — nothing can be lost. A stored diary
        // with entries (or a PIN lock) keeps the real conflict warning.
        if (result.ok || result.error !== "changed" || args.baseRev !== "") {
          return result;
        }
        const stored = await api.loadLibrary({});
        if (!stored.head || stored.head.lock) return result;
        if (Object.keys(stored.photos).length > 0) return result;
        if (typeof stored.head.body !== "string") return result;
        try {
          const body = JSON.parse(stored.head.body) as { notes?: unknown };
          if (!Array.isArray(body.notes) || body.notes.length > 0) return result;
        } catch {
          return result;
        }
        return api.saveLibrary({ ...args, baseRev: stored.head.rev });
      },
    };
    // The original app mounts itself on #root and renders its own
    // loading / lock / error screens from there.
    import("./dinlipi/original.js").catch(() => setFailed(true));
  }, []);

  if (failed) {
    return (
      <div
        style={{
          minHeight: "100dvh",
          display: "grid",
          placeItems: "center",
          background: "#f3ede0",
          color: "#241a13",
          fontFamily: '"Hind Siliguri", system-ui, sans-serif',
          padding: 24,
          textAlign: "center",
        }}
      >
        <div>
          <h1 style={{ fontSize: 22, marginBottom: 8 }}>দিনলিপি খোলা যায়নি</h1>
          <p style={{ marginBottom: 16 }}>
            আগের তথ্য মুছে ফেলা হয়নি। সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।
          </p>
          <button
            type="button"
            onClick={() => window.location.reload()}
            style={{
              minHeight: 44,
              padding: "0 20px",
              border: 0,
              borderRadius: 8,
              background: "#732f17",
              color: "#f8f3e8",
              font: "inherit",
              cursor: "pointer",
            }}
          >
            আবার চেষ্টা করুন
          </button>
        </div>
      </div>
    );
  }

  return <div id="root" />;
}
