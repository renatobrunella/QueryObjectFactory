// Feature-detect native Popover API; load polyfill only when missing.
if (!Object.hasOwn(HTMLElement.prototype, "popover")) {
  import("https://unpkg.com/@oddbird/popover-polyfill@latest/dist/popover.min.js");
}

/* ==========================================================================
   Two-state Dark Mode Toggle (Modern Web Guidance)
   ========================================================================== */
(function initThemeToggle() {
  const meta = document.querySelector('meta[name="color-scheme"]');
  const btn = document.getElementById("theme-toggle");
  if (!meta || !btn) return;

  const media = window.matchMedia("(prefers-color-scheme: dark)");

  function getStored() {
    try {
      return localStorage.getItem("color-scheme");
    } catch {
      return null;
    }
  }

  function setStored(value) {
    try {
      if (value) localStorage.setItem("color-scheme", value);
      else localStorage.removeItem("color-scheme");
    } catch {
      // Storage blocked; still apply to current page.
    }
  }

  function apply(value) {
    meta.content = value ?? "light dark";
  }

  btn.addEventListener("click", () => {
    const system = media.matches ? "dark" : "light";
    const current = getStored() ?? system;
    const target = current === "dark" ? "light" : "dark";
    const nextStored = target === system ? null : target;
    setStored(nextStored);
    apply(nextStored);
  });

  window.addEventListener("storage", (event) => {
    if (event.key === "color-scheme") {
      apply(event.newValue);
    }
  });
})();

/* ==========================================================================
   Responsive Navbar Measurement (Modern Web Guidance)
   ========================================================================== */
(function initNavbar() {
  const header = document.querySelector(".site-header");
  const inner = header?.querySelector(".header-inner");
  const menu = document.getElementById("site-menu");
  if (!header || !inner || !menu) return;

  let lastCollapsedWidth = 0;

  function updateLayout() {
    const wasWide = header.classList.contains("is-wide");
    const currentWidth = header.clientWidth;

    if (!wasWide && currentWidth <= lastCollapsedWidth) {
      return;
    }

    const wasOpen = !wasWide && menu.matches(":popover-open");
    header.classList.add("is-measuring", "is-wide");
    menu.removeAttribute("popover");

    const fits = inner.scrollWidth <= inner.clientWidth;

    if (fits) {
      lastCollapsedWidth = 0;
    } else {
      header.classList.remove("is-wide");
      menu.setAttribute("popover", "auto");
      lastCollapsedWidth = currentWidth;
      if (wasOpen && typeof menu.showPopover === "function") {
        try {
          menu.showPopover();
        } catch {
          // Ignore if polyfill has not finished upgrading.
        }
      }
    }

    requestAnimationFrame(() => header.classList.remove("is-measuring"));
  }

  const ro = new ResizeObserver(updateLayout);
  ro.observe(header);
  ro.observe(menu);
  updateLayout();
})();

/* ==========================================================================
   Copy-to-Clipboard on Code Blocks
   ========================================================================== */
(function initCopyButtons() {
  for (const btn of document.querySelectorAll(".copy-btn")) {
    btn.addEventListener("click", async () => {
      const code = btn.closest(".code-block")?.querySelector("pre code")?.textContent ?? "";
      try {
        await navigator.clipboard.writeText(code);
        const orig = btn.textContent;
        btn.textContent = "Copied";
        setTimeout(() => {
          btn.textContent = orig;
        }, 1500);
      } catch {
        btn.textContent = "Failed";
      }
    });
  }
})();

/* ==========================================================================
   TOC Active Section Highlighting & Filter
   ========================================================================== */
(function initToc() {
  const tocList = document.getElementById("toc-list");
  if (!tocList) return;

  const filterInput = document.getElementById("toc-filter");
  const items = Array.from(tocList.querySelectorAll("li"));

  if (filterInput) {
    filterInput.addEventListener("input", () => {
      const q = filterInput.value.trim().toLowerCase();
      for (const li of items) {
        const text = li.textContent.toLowerCase();
        li.classList.toggle("toc-item-hidden", q.length > 0 && !text.includes(q));
      }
    });
  }

  const links = new Map();
  const headings = [];
  for (const a of tocList.querySelectorAll("a[href^='#']")) {
    const id = a.getAttribute("href").slice(1);
    const el = document.getElementById(id);
    if (el) {
      links.set(id, a);
      headings.push(el);
    }
  }

  if (headings.length === 0) return;

  let activeId = null;
  function setActive(id) {
    if (id === activeId) return;
    if (activeId) links.get(activeId)?.classList.remove("is-active");
    activeId = id;
    const link = links.get(id);
    if (link) {
      link.classList.add("is-active");
    }
  }

  const observer = new IntersectionObserver(
    (entries) => {
      const visible = entries
        .filter((e) => e.isIntersecting)
        .sort((a, b) => a.boundingClientRect.top - b.boundingClientRect.top);
      if (visible.length > 0) {
        setActive(visible[0].target.id);
      }
    },
    { rootMargin: "-72px 0px -70% 0px", threshold: 0 }
  );

  for (const h of headings) observer.observe(h);
})();
