// Vista website: mobile menu, theme switch, and the live list of released jars.

(function () {
  'use strict';

  var THEME_KEY = 'vista-theme';

  function applyTheme(dark) {
    document.body.classList.toggle('dark', dark);
    // Also on <html>, so the gutters around the page and the scrollbar follow the theme.
    document.documentElement.classList.toggle('dark', dark);
    var button = document.querySelector('.theme-toggle');
    if (button) button.textContent = dark ? 'Light' : 'Dark';
  }

  function initTheme() {
    var stored = null;
    try { stored = localStorage.getItem(THEME_KEY); } catch (e) { /* private mode */ }
    if (stored === 'dark') applyTheme(true);
    else if (stored === null && window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches) applyTheme(true);
    var button = document.querySelector('.theme-toggle');
    if (button) {
      button.addEventListener('click', function () {
        var dark = !document.body.classList.contains('dark');
        applyTheme(dark);
        try { localStorage.setItem(THEME_KEY, dark ? 'dark' : 'light'); } catch (e) { /* ignore */ }
      });
    }
  }

  function initMenu() {
    var toggle = document.querySelector('.menu-toggle');
    var nav = document.querySelector('.site-nav');
    if (!toggle || !nav) return;
    toggle.addEventListener('click', function () {
      var open = nav.classList.toggle('open');
      toggle.setAttribute('aria-expanded', String(open));
    });
  }

  // ---- downloads ---------------------------------------------------------
  // The releases branch holds releases/<minecraft>/<mod version>/<jar>: one
  // folder per Minecraft version, and inside it the mod plus the jars it loads
  // with. Read the tree from the GitHub API so the page never lists a stale
  // hand-written table.

  var REPO = 'PiBOH/cameramc';
  var BRANCH = 'releases';

  function el(tag, className, text) {
    var node = document.createElement(tag);
    if (className) node.className = className;
    if (text) node.textContent = text;
    return node;
  }

  // What each jar in a release folder is for, read from its file name.
  function describeJar(name) {
    if (/^vista-/.test(name)) return 'Vista: install this one';
    if (/^moonlight-/.test(name)) return 'Moonlight: required by Vista';
    if (/^codecui-/.test(name)) return 'Library, also bundled in Moonlight';
    return 'Companion library';
  }

  function renderTree(tree) {
    var host = document.getElementById('release-list');
    if (!host) return;
    var jars = (tree.tree || []).filter(function (entry) {
      return entry.type === 'blob' &&
        /^releases\/[^/]+\/[^/]+\/[^/]+\.jar$/.test(entry.path) &&
        !/-sources\.jar$/.test(entry.path);
    });
    if (!jars.length) {
      host.replaceChildren(el('p', 'notice warning', 'No jar has been published on the releases branch yet.'));
      return;
    }
    var byMinecraft = new Map();
    jars.forEach(function (jar) {
      var parts = jar.path.split('/');
      var mc = parts[1];
      if (!byMinecraft.has(mc)) byMinecraft.set(mc, { version: parts[2], jars: [] });
      var group = byMinecraft.get(mc);
      group.version = parts[2];
      group.jars.push(jar);
    });
    var versions = Array.from(byMinecraft.keys()).sort(function (a, b) {
      return b.localeCompare(a, undefined, { numeric: true });
    });

    host.replaceChildren();
    versions.forEach(function (mc) {
      var group = byMinecraft.get(mc);
      host.appendChild(el('h2', null, 'Minecraft ' + mc + ' / Vista ' + group.version));
      var table = el('table');
      table.appendChild(el('caption', null, 'Put the Vista jar and the Moonlight jar in mods/, together with the Fabric API.'));
      var head = document.createElement('tr');
      head.appendChild(el('th', null, 'File'));
      head.appendChild(el('th', null, 'What it is'));
      head.appendChild(el('th', null, 'Download'));
      table.appendChild(head);
      group.jars.sort(function (a, b) {
        return a.path.localeCompare(b.path, undefined, { numeric: true });
      }).forEach(function (jar) {
        var name = jar.path.split('/').pop();
        var row = document.createElement('tr');
        row.appendChild(el('td', null, name));
        row.appendChild(el('td', null, describeJar(name)));
        var cell = document.createElement('td');
        var link = el('a', null, 'Download');
        link.href = 'https://raw.githubusercontent.com/' + REPO + '/' + BRANCH + '/' + jar.path;
        cell.appendChild(link);
        row.appendChild(cell);
        table.appendChild(row);
      });
      host.appendChild(table);
    });
  }

  function initDownloads() {
    var host = document.getElementById('release-list');
    if (!host) return;
    host.replaceChildren(el('p', 'small', 'Reading the releases branch…'));
    fetch('https://api.github.com/repos/' + REPO + '/git/trees/' + BRANCH + '?recursive=1', {
      headers: { Accept: 'application/vnd.github+json' }
    }).then(function (response) {
      if (!response.ok) throw new Error('HTTP ' + response.status);
      return response.json();
    }).then(renderTree).catch(function (error) {
      host.replaceChildren();
      var notice = el('p', 'notice warning');
      notice.appendChild(document.createTextNode('Could not read the release list (' + error.message + '). '));
      var link = el('a', null, 'Browse the releases branch on GitHub');
      link.href = 'https://github.com/' + REPO + '/tree/' + BRANCH;
      notice.appendChild(link);
      notice.appendChild(document.createTextNode('.'));
      host.appendChild(notice);
    });
  }

  // ---- Fabric API --------------------------------------------------------
  // The downloads page carries the only direct links for both the mod and the
  // Fabric API. Rows are keyed by Minecraft version and filled in from Modrinth
  // on load, so the newest build for every version is what is linked.

  function initFabricApi() {
    var rows = Array.prototype.slice.call(document.querySelectorAll('#fabric-api-table tr[data-mc]'));
    if (!rows.length) return;

    rows.forEach(function (row) {
      var mc = row.getAttribute('data-mc');
      var query = 'https://api.modrinth.com/v2/project/fabric-api/version?loaders=' +
        encodeURIComponent('["fabric"]') + '&game_versions=' + encodeURIComponent('["' + mc + '"]');
      var versionCell = row.querySelector('.fa-version');
      var linkCell = row.querySelector('.fa-link');

      fetch(query, { headers: { Accept: 'application/json' } }).then(function (response) {
        if (!response.ok) throw new Error('HTTP ' + response.status);
        return response.json();
      }).then(function (versions) {
        if (!versions.length) throw new Error('no build');
        versions.sort(function (a, b) { return a.date_published < b.date_published ? 1 : -1; });
        var latest = versions[0];
        var file = (latest.files || []).filter(function (f) { return f.primary; })[0] || (latest.files || [])[0];
        versionCell.textContent = latest.version_number;
        if (file) {
          var link = el('a', null, 'Download');
          link.href = file.url;
          link.rel = 'noopener';
          linkCell.replaceChildren(link);
        } else {
          linkCell.textContent = '--';
        }
      }).catch(function () {
        versionCell.textContent = 'not available';
        linkCell.textContent = '--';
      });
    });
  }

  document.addEventListener('DOMContentLoaded', function () {
    initTheme();
    initMenu();
    initDownloads();
    initFabricApi();
  });
})();
