/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

(function () {
  "use strict";

  const pageWindow = typeof window.wrappedJSObject !== "undefined" ? window.wrappedJSObject : window;
  const pageDocument = typeof document.wrappedJSObject !== "undefined" ? document.wrappedJSObject : document;

  const defineVisible = (target, prop, value) => {
    if (!target) return;
    try {
      Object.defineProperty(target, prop, {
        value,
        configurable: true,
        writable: false,
      });
    } catch (_) {
      // Ignore sites that freeze or lock visibility descriptors.
    }
  };

  const docProto = pageWindow.Document && pageWindow.Document.prototype;
  defineVisible(docProto, "hidden", false);
  defineVisible(docProto, "visibilityState", "visible");
  defineVisible(docProto, "webkitHidden", false);
  defineVisible(docProto, "webkitVisibilityState", "visible");
  defineVisible(pageDocument, "hidden", false);
  defineVisible(pageDocument, "visibilityState", "visible");
  defineVisible(pageDocument, "webkitHidden", false);
  defineVisible(pageDocument, "webkitVisibilityState", "visible");

  const blockVisibility = (event) => {
    if (event.type === "visibilitychange" || event.type === "webkitvisibilitychange") {
      event.stopImmediatePropagation();
    }
  };

  window.addEventListener("visibilitychange", blockVisibility, true);
  document.addEventListener("visibilitychange", blockVisibility, true);
  window.addEventListener("webkitvisibilitychange", blockVisibility, true);
  document.addEventListener("webkitvisibilitychange", blockVisibility, true);
})();
