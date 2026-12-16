// Keep the original Pages key, revision check, encrypted head and photo map.
// A damaged library is not a first visit: never replace it with an empty one.
(function () {
  var KEY = "dinlipi-pages-library";
  function read() {
    var raw;
    try {
      raw = localStorage.getItem(KEY);
    } catch {
      // In a sandbox with disabled storage, the save alert allows export.
      return { head: null, photos: {} };
    }
    if (raw === null) return { head: null, photos: {} };
    var data = JSON.parse(raw);
    var head = data?.head;
    if (!head || (head.lock
      ? typeof head.body?.iv !== 'string' || typeof head.body?.cipher !== 'string'
      : typeof head.body !== 'string')) throw new Error('Invalid stored diary');
    return { head: data.head, photos: data.photos || {} };
  }
  window.__dinlipiStore = {
    load: function () {
      return Promise.resolve(read());
    },
    watch: function (changed) {
      window.addEventListener('storage', event => {
        if ((event.key === KEY || event.key === null) && event.storageArea === localStorage) changed();
      });
    },
    save: function (args) {
      try {
        var current = read();
        var currentRev = current.head ? current.head.rev : "";
        if (args.baseRev !== currentRev) {
          return Promise.resolve({ ok: false, error: "changed" });
        }
        var photos = Object.assign({}, current.photos, args.photos || {});
        (args.deleted || []).forEach(function (id) { delete photos[id]; });
        const value = JSON.stringify({ head: args.head, photos });
        try {
          localStorage.setItem(KEY, value);
        } catch (error) {
          if (error.name !== 'QuotaExceededError') throw error;
          // A staged copy can itself fill the remaining space. Only release
          // our own duplicate; never delete the last committed library.
          const key = 'dinlipi-pending-save', pending = localStorage.getItem(key);
          if (JSON.parse(pending)?.head?.rev !== args.head.rev) throw error;
          localStorage.removeItem(key);
          try { localStorage.setItem(KEY, value); }
          catch (retry) { localStorage.setItem(key, pending); throw retry; }
        }
        return Promise.resolve({ ok: true });
      } catch (e) {
        return Promise.resolve({ ok: false, error: e.name === 'QuotaExceededError' ? 'quota' : 'storage' });
      }
    }
  };
})();
