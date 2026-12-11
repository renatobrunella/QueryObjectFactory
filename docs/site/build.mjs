#!/usr/bin/env node
/**
 * Zero-dependency static site generator for QueryObjectFactory documentation.
 *
 * Reads README.md, docs/USER_MANUAL.md, and RELEASE_NOTES.md from the repo root
 * and outputs a modern static documentation site into target/site/.
 */

import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, "../..");
const OUT_DIR = path.join(ROOT, "target", "site");
const REPO_URL = "https://github.com/renatobrunella/QueryObjectFactory";

/* ==========================================================================
   Utilities
   ========================================================================== */

function escapeHtml(str) {
  return str
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

/**
 * GitHub-compatible heading slugifier.
 */
function slugify(rawText, slugCounts) {
  const plain = rawText
    .replace(/`([^`]+)`/g, "$1")
    .replace(/\[([^\]]+)\]\([^)]+\)/g, "$1")
    .replace(/[*_~]/g, "")
    .trim()
    .toLowerCase();

  let slug = plain
    .replace(/[^\p{L}\p{N}\s-]/gu, "")
    .replace(/\s+/g, "-")
    .replace(/-+/g, "-")
    .replace(/^-|-$/g, "");

  if (!slug) slug = "section";

  const count = slugCounts.get(slug) ?? 0;
  slugCounts.set(slug, count + 1);
  return count === 0 ? slug : `${slug}-${count}`;
}

function detectVersion() {
  const readme = fs.readFileSync(path.join(ROOT, "README.md"), "utf8");
  const mavenMatch = readme.match(/<artifactId>qof<\/artifactId>\s*<version>([^<]+)<\/version>/);
  if (mavenMatch) return mavenMatch[1].trim();

  const pom = fs.readFileSync(path.join(ROOT, "pom.xml"), "utf8");
  const pomMatch = pom.match(/<artifactId>qof<\/artifactId>[\s\S]*?<version>([^<]+)<\/version>/);
  return pomMatch ? pomMatch[1].replace(/-SNAPSHOT$/, "").trim() : "2.0.0";
}

/* ==========================================================================
   Lightweight Build-Time Syntax Highlighter
   ========================================================================== */

function highlightCode(code, lang) {
  const l = (lang || "").toLowerCase();
  if (l === "java") return highlightJava(code);
  if (l === "xml" || l === "html") return highlightXml(code);
  if (l === "sql") return highlightSql(code);
  return escapeHtml(code);
}

function highlightByTokens(code, tokenRegex, classify) {
  let out = "";
  let lastIndex = 0;
  for (const match of code.matchAll(tokenRegex)) {
    const idx = match.index;
    if (idx > lastIndex) {
      out += escapeHtml(code.slice(lastIndex, idx));
    }
    const cls = classify(match);
    const text = escapeHtml(match[0]);
    out += cls ? `<span class="${cls}">${text}</span>` : text;
    lastIndex = idx + match[0].length;
  }
  if (lastIndex < code.length) {
    out += escapeHtml(code.slice(lastIndex));
  }
  return out;
}

const JAVA_KEYWORDS = new Set([
  "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char",
  "class", "continue", "default", "do", "double", "else", "enum", "extends",
  "final", "finally", "float", "for", "if", "implements", "import", "instanceof",
  "int", "interface", "long", "module", "native", "new", "null", "package",
  "private", "protected", "public", "record", "requires", "return", "sealed",
  "short", "static", "super", "switch", "synchronized", "this", "throw", "throws",
  "transient", "true", "false", "try", "var", "void", "volatile", "while", "yield"
]);

function highlightJava(code) {
  const re =
    /(\/\*[\s\S]*?\*\/|\/\/[^\n]*|"""[\s\S]*?"""|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|@[A-Za-z_]\w*|\b\d+(?:\.\d+)?[lLfFdD]?\b|\b[A-Za-z_]\w*\b)/g;
  return highlightByTokens(code, re, (m) => {
    const t = m[0];
    if (t.startsWith("//") || t.startsWith("/*")) return "tok-com";
    if (t.startsWith('"') || t.startsWith("'")) return "tok-str";
    if (t.startsWith("@")) return "tok-ann";
    if (/^\d/.test(t)) return "tok-num";
    if (JAVA_KEYWORDS.has(t)) return "tok-kw";
    if (/^[A-Z][A-Za-z0-9_]*$/.test(t)) return "tok-type";
    return null;
  });
}

function highlightXml(code) {
  const re = /(<!--[\s\S]*?-->|<\/?[A-Za-z_][\w:.-]*|\/?>|"[^"]*"|\b[A-Za-z_][\w:.-]*(?==))/g;
  return highlightByTokens(code, re, (m) => {
    const t = m[0];
    if (t.startsWith("<!--")) return "tok-com";
    if (t.startsWith('"')) return "tok-str";
    if (t.startsWith("<") || t === ">" || t === "/>") return "tok-tag";
    return "tok-attr";
  });
}

const SQL_KEYWORDS = new Set([
  "SELECT", "FROM", "WHERE", "INSERT", "INTO", "VALUES", "UPDATE", "SET",
  "DELETE", "CREATE", "TABLE", "INDEX", "DROP", "ALTER", "JOIN", "LEFT",
  "RIGHT", "INNER", "OUTER", "ON", "AND", "OR", "NOT", "IN", "IS", "NULL",
  "LIKE", "ORDER", "BY", "GROUP", "HAVING", "LIMIT", "OFFSET", "AS", "CALL",
  "DISTINCT", "COUNT", "SUM", "AVG", "MIN", "MAX", "BETWEEN", "ASC", "DESC"
]);

function highlightSql(code) {
  const re = /(--[^\n]*|'[^']*'|\b\d+(?:\.\d+)?\b|\b[A-Za-z_]\w*\b)/g;
  return highlightByTokens(code, re, (m) => {
    const t = m[0];
    if (t.startsWith("--")) return "tok-com";
    if (t.startsWith("'")) return "tok-str";
    if (/^\d/.test(t)) return "tok-num";
    if (SQL_KEYWORDS.has(t.toUpperCase())) return "tok-kw";
    return null;
  });
}

/* ==========================================================================
   GFM Markdown Renderer
   ========================================================================== */

function rewriteHref(href) {
  if (href === "docs/USER_MANUAL.md" || href === "USER_MANUAL.md") return "manual.html";
  if (href.startsWith("docs/USER_MANUAL.md#")) return "manual.html" + href.slice("docs/USER_MANUAL.md".length);
  if (href === "RELEASE_NOTES.md") return "release-notes.html";
  if (href.startsWith("RELEASE_NOTES.md#")) return "release-notes.html" + href.slice("RELEASE_NOTES.md".length);
  if (href === "README.md") return "index.html";
  return href;
}

function renderInline(text) {
  // 1. Extract inline code spans into placeholders so nothing inside them is parsed.
  const codeSpans = [];
  let s = text.replace(/`([^`]+)`/g, (_, code) => {
    const idx = codeSpans.length;
    codeSpans.push(`<code>${escapeHtml(code)}</code>`);
    return `\u0000CODE${idx}\u0000`;
  });

  // 2. Escape raw HTML outside code spans.
  s = escapeHtml(s);

  // 3. Links [label](href)
  s = s.replace(/\[([^\]]+)\]\(([^)\s]+)\)/g, (_, label, href) => {
    const resolved = rewriteHref(href);
    const isExternal = /^https?:\/\//.test(resolved);
    const extra = isExternal ? ' target="_blank" rel="noopener noreferrer"' : "";
    return `<a href="${escapeHtml(resolved)}"${extra}>${label}</a>`;
  });

  // 4. Bold, italic, strikethrough
  s = s.replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");
  s = s.replace(/~~([^~]+)~~/g, "<del>$1</del>");
  s = s.replace(/(^|[^\w])\*([^*\n]+)\*(?=[^\w]|$)/g, "$1<em>$2</em>");

  // 5. Restore code spans
  s = s.replace(/\u0000CODE(\d+)\u0000/g, (_, i) => codeSpans[Number(i)]);
  return s;
}

function splitTableRow(line) {
  let trimmed = line.trim();
  if (trimmed.startsWith("|")) trimmed = trimmed.slice(1);
  if (trimmed.endsWith("|")) trimmed = trimmed.slice(0, -1);

  const cells = [];
  let current = "";
  let inCode = false;
  for (let i = 0; i < trimmed.length; i++) {
    const ch = trimmed[i];
    if (ch === "`") {
      inCode = !inCode;
      current += ch;
    } else if (ch === "\\" && trimmed[i + 1] === "|") {
      current += "|";
      i++;
    } else if (ch === "|" && !inCode) {
      cells.push(current.trim());
      current = "";
    } else {
      current += ch;
    }
  }
  cells.push(current.trim());
  return cells;
}

function isTableSeparator(line) {
  return /^\s*\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)+\|?\s*$/.test(line);
}

function renderMarkdown(md, options = {}) {
  const { stripFirstH1 = false, stripContentsSection = false } = options;
  const lines = md.replace(/\r\n/g, "\n").split("\n");
  const slugCounts = new Map();
  const headings = [];
  const out = [];

  let i = 0;
  let skippedFirstH1 = false;

  while (i < lines.length) {
    const line = lines[i];

    // Blank line
    if (/^\s*$/.test(line)) {
      i++;
      continue;
    }

    // Fenced code block
    const fenceMatch = line.match(/^```([\w-]*)\s*$/);
    if (fenceMatch) {
      const lang = fenceMatch[1] || "";
      const codeLines = [];
      i++;
      while (i < lines.length && !/^```\s*$/.test(lines[i])) {
        codeLines.push(lines[i]);
        i++;
      }
      i++; // skip closing ```
      const rawCode = codeLines.join("\n");
      const highlighted = highlightCode(rawCode, lang);
      const label = lang || "text";
      out.push(
        `<div class="code-block">` +
          `<div class="code-block-header"><span>${escapeHtml(label)}</span>` +
          `<button type="button" class="copy-btn">Copy</button></div>` +
          `<pre><code class="language-${escapeHtml(label)}">${highlighted}</code></pre>` +
        `</div>`
      );
      continue;
    }

    // Horizontal rule
    if (/^\s*([-*_])\1{2,}\s*$/.test(line)) {
      out.push("<hr>");
      i++;
      continue;
    }

    // Heading
    const headingMatch = line.match(/^(#{1,4})\s+(.+?)\s*$/);
    if (headingMatch) {
      const level = headingMatch[1].length;
      const rawTitle = headingMatch[2];
      i++;

      if (level === 1 && stripFirstH1 && !skippedFirstH1) {
        skippedFirstH1 = true;
        continue;
      }

      // Optionally strip manual "## Contents" block when sidebar TOC replaces it
      if (stripContentsSection && level === 2 && rawTitle.toLowerCase() === "contents") {
        while (i < lines.length && !/^##\s+/.test(lines[i]) && !/^---\s*$/.test(lines[i])) {
          i++;
        }
        if (i < lines.length && /^---\s*$/.test(lines[i])) i++;
        continue;
      }

      const id = slugify(rawTitle, slugCounts);
      const plainTitle = rawTitle.replace(/`([^`]+)`/g, "$1").replace(/[*_~]/g, "");
      if (level === 2 || level === 3) {
        headings.push({ level, id, title: plainTitle });
      }
      const anchor =
        level >= 2
          ? `<a class="heading-anchor" href="#${id}" aria-label="Link to ${escapeHtml(plainTitle)}">#</a>`
          : "";
      out.push(`<h${level} id="${id}">${renderInline(rawTitle)}${anchor}</h${level}>`);
      continue;
    }

    // GFM Table
    if (line.includes("|") && i + 1 < lines.length && isTableSeparator(lines[i + 1])) {
      const headerCells = splitTableRow(line);
      i += 2; // skip header + separator
      const bodyRows = [];
      while (i < lines.length && lines[i].trim() !== "" && lines[i].includes("|")) {
        bodyRows.push(splitTableRow(lines[i]));
        i++;
      }
      const thead = `<thead><tr>${headerCells.map((c) => `<th scope="col">${renderInline(c)}</th>`).join("")}</tr></thead>`;
      const tbody = `<tbody>${bodyRows
        .map((row) => `<tr>${row.map((c) => `<td>${renderInline(c)}</td>`).join("")}</tr>`)
        .join("")}</tbody>`;
      out.push(
        `<div tabindex="0" role="region" aria-label="Reference table" class="table-wrapper">` +
          `<table>${thead}${tbody}</table>` +
        `</div>`
      );
      continue;
    }

    // Blockquote
    if (/^\s*>\s?/.test(line)) {
      const quoteLines = [];
      while (i < lines.length && /^\s*>\s?/.test(lines[i])) {
        quoteLines.push(lines[i].replace(/^\s*>\s?/, ""));
        i++;
      }
      const inner = renderMarkdown(quoteLines.join("\n"));
      out.push(`<blockquote>${inner.html}</blockquote>`);
      continue;
    }

    // Lists (unordered or ordered, supporting wrapped continuation lines & 1-level nesting)
    const listStart = line.match(/^(\s*)([-*]|\d+\.)\s+(.*)$/);
    if (listStart) {
      const { html: listHtml, nextIndex } = parseList(lines, i);
      out.push(listHtml);
      i = nextIndex;
      continue;
    }

    // Paragraph (collect contiguous lines until blank or block starter)
    const paraLines = [];
    while (
      i < lines.length &&
      !/^\s*$/.test(lines[i]) &&
      !/^```/.test(lines[i]) &&
      !/^#{1,4}\s+/.test(lines[i]) &&
      !/^\s*([-*_])\1{2,}\s*$/.test(lines[i]) &&
      !/^\s*>\s?/.test(lines[i]) &&
      !/^\s*([-*]|\d+\.)\s+/.test(lines[i]) &&
      !(lines[i].includes("|") && i + 1 < lines.length && isTableSeparator(lines[i + 1]))
    ) {
      paraLines.push(lines[i].trim());
      i++;
    }
    out.push(`<p>${renderInline(paraLines.join(" "))}</p>`);
  }

  return { html: out.join("\n"), headings };
}

function parseList(lines, startIndex) {
  const firstMatch = lines[startIndex].match(/^(\s*)([-*]|\d+\.)\s+(.*)$/);
  const baseIndent = firstMatch[1].length;
  const tag = /^\d+\.$/.test(firstMatch[2]) ? "ol" : "ul";
  const items = [];
  let i = startIndex;

  while (i < lines.length) {
    const line = lines[i];
    if (/^\s*$/.test(line)) {
      // Check if list continues after blank line at same indent
      if (i + 1 < lines.length) {
        const nextMatch = lines[i + 1].match(/^(\s*)([-*]|\d+\.)\s+/);
        if (nextMatch && nextMatch[1].length === baseIndent) {
          i++;
          continue;
        }
      }
      break;
    }

    const match = line.match(/^(\s*)([-*]|\d+\.)\s+(.*)$/);
    if (match) {
      const indent = match[1].length;
      const itemTag = /^\d+\.$/.test(match[2]) ? "ol" : "ul";
      if (indent < baseIndent) break;
      if (indent > baseIndent && items.length > 0) {
        const nested = parseList(lines, i);
        items[items.length - 1].nested.push(nested.html);
        i = nested.nextIndex;
        continue;
      }
      if (indent === baseIndent && itemTag !== tag) break;

      items.push({ text: [match[3].trim()], nested: [] });
      i++;
      continue;
    }

    // Continuation line for the current list item
    if (items.length > 0 && /^\s+\S/.test(line) && !/^```/.test(line.trim())) {
      items[items.length - 1].text.push(line.trim());
      i++;
      continue;
    }

    break;
  }

  const inner = items
    .map((item) => `<li>${renderInline(item.text.join(" "))}${item.nested.join("")}</li>`)
    .join("\n");
  return { html: `<${tag}>\n${inner}\n</${tag}>`, nextIndex: i };
}

/* ==========================================================================
   Page Layout Shell
   ========================================================================== */

function renderPage({ title, description, activeNav, version, heroHtml = "", bodyHtml, toc = null }) {
  const navItems = [
    { id: "home", label: "Overview", href: "index.html" },
    { id: "manual", label: "User Manual", href: "manual.html" },
    { id: "release-notes", label: "Release Notes", href: "release-notes.html" },
    { id: "javadoc", label: "Javadoc", href: "apidocs/index.html" },
    { id: "github", label: "GitHub", href: REPO_URL, external: true }
  ];

  const navLinks = navItems
    .map((item) => {
      const current = item.id === activeNav ? ' aria-current="page"' : "";
      const ext = item.external ? ' target="_blank" rel="noopener noreferrer"' : "";
      return `<li><a href="${item.href}"${current}${ext}>${escapeHtml(item.label)}</a></li>`;
    })
    .join("\n          ");

  const mainContent = toc
    ? `<div class="page-shell">
        <div class="docs-layout">
          <aside class="toc-sidebar" aria-label="Table of contents">
            <div class="toc-header">
              <p class="toc-title">On this page</p>
            </div>
            <label for="toc-filter" class="sr-only">Filter sections</label>
            <input id="toc-filter" class="toc-filter" type="search" placeholder="Filter sections..." autocomplete="off">
            <ul id="toc-list" class="toc-list">
              ${toc
                .map(
                  (h) =>
                    `<li class="toc-item-h${h.level}"><a href="#${h.id}">${escapeHtml(h.title)}</a></li>`
                )
                .join("\n              ")}
            </ul>
          </aside>
          <article class="prose">
            ${bodyHtml}
          </article>
        </div>
      </div>`
    : `<div class="page-shell">
        <article class="prose">
          ${bodyHtml}
        </article>
      </div>`;

  return `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="color-scheme" content="light dark">
  <script>
    try {
      document.querySelector('meta[name="color-scheme"]').content = localStorage.getItem("color-scheme") ?? "light dark";
    } catch {}
  </script>
  <title>${escapeHtml(title)}</title>
  <meta name="description" content="${escapeHtml(description)}">
  <link rel="stylesheet" href="styles.css">
</head>
<body>
  <a class="skip-link" href="#main-content">Skip to content</a>

  <header class="site-header">
    <div class="header-inner">
      <a class="site-logo" href="index.html">
        <span class="logo-mark" aria-hidden="true">QOF</span>
        <span>QueryObjectFactory</span>
        <span class="version-pill">v${escapeHtml(version)}</span>
      </a>

      <div class="header-controls">
        <nav class="site-nav" aria-label="Primary">
          <button
            class="menu-button"
            type="button"
            popovertarget="site-menu"
            popovertargetaction="toggle"
            aria-controls="site-menu"
          >
            <svg width="16" height="16" viewBox="0 0 16 16" fill="currentColor" aria-hidden="true">
              <path d="M1.5 3.25a.75.75 0 0 1 .75-.75h11.5a.75.75 0 0 1 0 1.5H2.25a.75.75 0 0 1-.75-.75Zm0 4.75a.75.75 0 0 1 .75-.75h11.5a.75.75 0 0 1 0 1.5H2.25a.75.75 0 0 1-.75-.75Zm0 4.75a.75.75 0 0 1 .75-.75h11.5a.75.75 0 0 1 0 1.5H2.25a.75.75 0 0 1-.75-.75Z"/>
            </svg>
            <span>Menu</span>
          </button>

          <ul id="site-menu" class="site-menu" popover="auto">
            ${navLinks}
          </ul>
        </nav>

        <button id="theme-toggle" class="theme-toggle" type="button">
          <span class="icon-dark">
            <svg width="16" height="16" viewBox="0 0 16 16" fill="currentColor" aria-hidden="true">
              <path d="M9.598 1.591a.75.75 0 0 1 .785-.175 7 7 0 1 1-8.967 8.967.75.75 0 0 1 .961-.96 5.5 5.5 0 0 0 7.046-7.046.75.75 0 0 1 .175-.786Z"/>
            </svg>
            <span class="sr-only">Switch to dark theme</span>
          </span>
          <span class="icon-light">
            <svg width="16" height="16" viewBox="0 0 16 16" fill="currentColor" aria-hidden="true">
              <path d="M8 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8ZM8 0a.75.75 0 0 1 .75.75v1.5a.75.75 0 0 1-1.5 0V.75A.75.75 0 0 1 8 0Zm0 13a.75.75 0 0 1 .75.75v1.5a.75.75 0 0 1-1.5 0v-1.5A.75.75 0 0 1 8 13ZM2.343 2.343a.75.75 0 0 1 1.061 0l1.06 1.061a.75.75 0 0 1-1.06 1.06l-1.06-1.06a.75.75 0 0 1 0-1.06Zm9.193 9.193a.75.75 0 0 1 1.06 0l1.061 1.06a.75.75 0 0 1-1.06 1.061l-1.061-1.06a.75.75 0 0 1 0-1.061ZM16 8a.75.75 0 0 1-.75.75h-1.5a.75.75 0 0 1 0-1.5h1.5A.75.75 0 0 1 16 8ZM3 8a.75.75 0 0 1-.75.75H.75a.75.75 0 0 1 0-1.5h1.5A.75.75 0 0 1 3 8Zm10.657-5.657a.75.75 0 0 1 0 1.061l-1.061 1.06a.75.75 0 1 1-1.06-1.06l1.06-1.06a.75.75 0 0 1 1.06 0Zm-9.193 9.193a.75.75 0 0 1 0 1.06l-1.06 1.061a.75.75 0 1 1-1.061-1.06l1.06-1.061a.75.75 0 0 1 1.061 0Z"/>
            </svg>
            <span class="sr-only">Switch to light theme</span>
          </span>
        </button>
      </div>
    </div>
  </header>

  <main id="main-content">
    ${heroHtml}
    ${mainContent}
  </main>

  <footer class="site-footer">
    <div class="footer-inner">
      <span>QueryObjectFactory (QOF) ${escapeHtml(version)} &middot; LGPL v3</span>
      <div class="footer-links">
        <a href="manual.html">User Manual</a>
        <a href="release-notes.html">Release Notes</a>
        <a href="apidocs/index.html">Javadoc</a>
        <a href="${REPO_URL}" target="_blank" rel="noopener noreferrer">GitHub</a>
        <a href="https://central.sonatype.com/artifact/uk.co.brunella.qof/qof" target="_blank" rel="noopener noreferrer">Maven Central</a>
      </div>
    </div>
  </footer>

  <script src="site.js" defer></script>
</body>
</html>
`;
}

/* ==========================================================================
   Build Pipeline
   ========================================================================== */

function copyDirIfExists(src, dest) {
  if (!fs.existsSync(src)) return false;
  fs.mkdirSync(dest, { recursive: true });
  fs.cpSync(src, dest, { recursive: true });
  return true;
}

function validateInternalAnchors(pageName, html) {
  const ids = new Set();
  for (const m of html.matchAll(/\sid="([^"]+)"/g)) {
    ids.add(m[1]);
  }
  const missing = [];
  for (const m of html.matchAll(/href="#([^"]+)"/g)) {
    if (!ids.has(m[1])) missing.push(m[1]);
  }
  if (missing.length > 0) {
    console.warn(`[warn] ${pageName}: unresolved anchor(s): ${[...new Set(missing)].join(", ")}`);
  }
}

function build() {
  fs.mkdirSync(OUT_DIR, { recursive: true });

  const version = detectVersion();
  const readmeMd = fs.readFileSync(path.join(ROOT, "README.md"), "utf8");
  const manualMd = fs.readFileSync(path.join(ROOT, "docs", "USER_MANUAL.md"), "utf8");
  const releaseNotesMd = fs.readFileSync(path.join(ROOT, "RELEASE_NOTES.md"), "utf8");

  // 1. Overview / Home (index.html)
  const readme = renderMarkdown(readmeMd, { stripFirstH1: true });
  const heroHtml = `
    <section class="hero">
      <div class="hero-inner">
        <p class="hero-eyebrow">Lightweight Runtime JDBC Bytecode Generator</p>
        <h1>QueryObjectFactory (QOF)</h1>
        <p class="hero-lead">
          Declare your SQL in annotations on a Java interface. At runtime, QOF generates the exact
          <code>PreparedStatement</code> and <code>ResultSet</code> bytecode you would write by hand—with
          zero reflection when queries run and no runtime dependencies.
        </p>
        <div class="hero-actions">
          <a class="btn btn-primary" href="manual.html">Read the User Manual</a>
          <a class="btn" href="apidocs/index.html">Browse Javadoc</a>
          <a class="btn" href="release-notes.html">Release Notes</a>
          <a class="btn" href="${REPO_URL}" target="_blank" rel="noopener noreferrer">GitHub</a>
        </div>
        <div class="hero-meta">
          <span><strong>Version:</strong> ${escapeHtml(version)}</span>
          <span><strong>Requires:</strong> Java 17+</span>
          <span><strong>Module:</strong> <code>uk.co.brunella.qof</code></span>
          <span><strong>License:</strong> LGPL v3</span>
        </div>
      </div>
    </section>
  `;
  const indexHtml = renderPage({
    title: `QueryObjectFactory (QOF) ${version}`,
    description: "Lightweight runtime JDBC bytecode generator for Java 17+ using annotations.",
    activeNav: "home",
    version,
    heroHtml,
    bodyHtml: readme.html
  });

  // 2. User Manual (manual.html)
  const manual = renderMarkdown(manualMd, { stripContentsSection: true });
  const manualHtml = renderPage({
    title: `User Manual — QueryObjectFactory ${version}`,
    description: "Complete QueryObjectFactory 2.0 User Manual covering queries, annotations, mapping, paging, adapters, customizers, and sessions.",
    activeNav: "manual",
    version,
    bodyHtml: manual.html,
    toc: manual.headings
  });

  // 3. Release Notes (release-notes.html)
  const releaseNotes = renderMarkdown(releaseNotesMd);
  const releaseNotesHtml = renderPage({
    title: `Release Notes — QueryObjectFactory ${version}`,
    description: "QueryObjectFactory release notes and migration guide.",
    activeNav: "release-notes",
    version,
    bodyHtml: releaseNotes.html,
    toc: releaseNotes.headings
  });

  // Write pages & static assets
  fs.writeFileSync(path.join(OUT_DIR, "index.html"), indexHtml, "utf8");
  fs.writeFileSync(path.join(OUT_DIR, "manual.html"), manualHtml, "utf8");
  fs.writeFileSync(path.join(OUT_DIR, "release-notes.html"), releaseNotesHtml, "utf8");
  fs.copyFileSync(path.join(__dirname, "styles.css"), path.join(OUT_DIR, "styles.css"));
  fs.copyFileSync(path.join(__dirname, "site.js"), path.join(OUT_DIR, "site.js"));
  fs.writeFileSync(path.join(OUT_DIR, ".nojekyll"), "", "utf8");

  // Copy Javadoc if Maven generated it in target/reports/apidocs (maven-javadoc-plugin 3.11+)
  const reportsApidocs = path.join(ROOT, "target", "reports", "apidocs");
  const siteApidocs = path.join(OUT_DIR, "apidocs");
  if (fs.existsSync(reportsApidocs)) {
    copyDirIfExists(reportsApidocs, siteApidocs);
    console.log("Copied Javadoc from target/reports/apidocs -> target/site/apidocs");
  } else if (fs.existsSync(siteApidocs)) {
    console.log("Using existing Javadoc in target/site/apidocs");
  } else {
    console.log("Note: Javadoc not found yet. Run 'mvn javadoc:javadoc' to include apidocs/.");
  }

  validateInternalAnchors("index.html", indexHtml);
  validateInternalAnchors("manual.html", manualHtml);
  validateInternalAnchors("release-notes.html", releaseNotesHtml);

  console.log(`Built QOF ${version} documentation site in ${path.relative(ROOT, OUT_DIR)}`);
}

build();
