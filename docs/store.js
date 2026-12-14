// Local store for the GitHub Pages build of দিনলিপি.
// Implements the same load/save interface the app uses in the Muse Space
// (window.__dinlipiStore), backed by this browser's localStorage.
// Entries therefore stay on the visitor's own device/browser and are
// separate from the Muse Space diary.
(function () {
  var KEY = "dinlipi-pages-library";
  function read() {
    try {
      var raw = localStorage.getItem(KEY);
      if (!raw) return { head: null, photos: {} };
      var data = JSON.parse(raw);
      return { head: data.head || null, photos: data.photos || {} };
    } catch (e) {
      return { head: null, photos: {} };
    }
  }
  window.__dinlipiStore = {
    load: function () {
      return Promise.resolve(read());
    },
    save: function (args) {
      try {
        var current = read();
        var currentRev = current.head ? current.head.rev : "";
        if (current.head && args.baseRev !== currentRev) {
          return Promise.resolve({ ok: false, error: "changed" });
        }
        var photos = Object.assign({}, current.photos, args.photos || {});
        (args.deleted || []).forEach(function (id) { delete photos[id]; });
        localStorage.setItem(KEY, JSON.stringify({ head: args.head, photos: photos }));
        return Promise.resolve({ ok: true });
      } catch (e) {
        return Promise.resolve({ ok: false, error: "storage" });
      }
    }
  };
})();
