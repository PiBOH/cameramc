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

  function rawUrl(path) {
    return 'https://raw.githubusercontent.com/' + REPO + '/' + BRANCH + '/' + path;
  }

  // Which jar a file is, and its version number, both read from the file name:
  // vista-<mod version>+<minecraft>.jar, moonlight-<minecraft>-<version>-fabric.jar,
  // codecui-fabric-<minecraft>-<version>.jar.
  function describeJar(name) {
    var m = /^vista-(.+?)\+[^+]+\.jar$/.exec(name);
    if (m) return { kind: 'vista', version: m[1] };
    m = /^moonlight-(.+)\.jar$/.exec(name);
    if (m) return { kind: 'moonlight', version: m[1].replace(/-fabric$/, '') };
    m = /^codecui-[^-]+-(.+)\.jar$/.exec(name);
    if (m) return { kind: 'codecui', version: m[1] };
    return null;
  }

  // One entry per Minecraft version: the folder name is the Minecraft version,
  // the folder inside it is the mod version the jars were built from.
  function collectJars(tree) {
    var groups = new Map();
    (tree.tree || []).forEach(function (entry) {
      if (entry.type !== 'blob' || /-sources\.jar$/i.test(entry.path)) return;
      var m = /^releases\/([^/]+)\/([^/]+)\/([^/]+\.jar)$/.exec(entry.path);
      if (!m) return;
      var info = describeJar(m[3]);
      if (!info) return;
      if (!groups.has(m[1])) groups.set(m[1], { mc: m[1], modVersion: m[2], jars: {} });
      var group = groups.get(m[1]);
      group.modVersion = m[2];
      group.jars[info.kind] = { version: info.version, path: entry.path };
    });
    return groups;
  }

  function fillJarCell(cell, entry, label) {
    if (!entry) {
      cell.textContent = 'not in this folder';
      return;
    }
    var link = el('a', null, label || entry.version);
    link.href = rawUrl(entry.path);
    link.rel = 'noopener';
    cell.replaceChildren(link);
  }

  function renderRows(groups, tbody) {
    tbody.replaceChildren();
    var versions = Array.from(groups.keys()).sort(function (a, b) {
      return b.localeCompare(a, undefined, { numeric: true });
    });
    versions.forEach(function (mc) {
      var group = groups.get(mc);
      var row = document.createElement('tr');
      row.setAttribute('data-mc', mc);
      row.appendChild(el('td', null, mc));

      var vistaCell = el('td', 'jar');
      fillJarCell(vistaCell, group.jars.vista, group.modVersion);
      row.appendChild(vistaCell);

      var apiCell = el('td');
      apiCell.setAttribute('data-fabric-api', mc);
      apiCell.textContent = 'reading…';
      row.appendChild(apiCell);

      var moonlightCell = el('td', 'jar');
      fillJarCell(moonlightCell, group.jars.moonlight);
      row.appendChild(moonlightCell);

      var codecCell = el('td', 'jar');
      fillJarCell(codecCell, group.jars.codecui);
      row.appendChild(codecCell);

      tbody.appendChild(row);
    });
    return versions;
  }

  function failReleaseList(tbody, status, message) {
    Array.prototype.forEach.call(tbody.querySelectorAll('td.jar'), function (cell) {
      cell.textContent = 'not available';
    });
    if (!status) return;
    status.replaceChildren();
    status.appendChild(document.createTextNode(message + ' '));
    var link = el('a', null, 'Open the releases branch on GitHub');
    link.href = 'https://github.com/' + REPO + '/tree/' + BRANCH;
    status.appendChild(link);
    status.appendChild(document.createTextNode('.'));
  }

  function initDownloads() {
    var tbody = document.getElementById('release-rows');
    var status = document.getElementById('release-status');
    if (!tbody) return;
    fetch('https://api.github.com/repos/' + REPO + '/git/trees/' + BRANCH + '?recursive=1', {
      headers: { Accept: 'application/vnd.github+json' }
    }).then(function (response) {
      if (!response.ok) throw new Error('HTTP ' + response.status);
      return response.json();
    }).then(function (tree) {
      var groups = collectJars(tree);
      if (!groups.size) {
        failReleaseList(tbody, status, 'No jar is published on the releases branch yet.');
      } else {
        var versions = renderRows(groups, tbody);
        if (status) {
          status.textContent = 'Read live from the releases branch: ' + versions.length +
            ' Minecraft version' + (versions.length === 1 ? '' : 's') +
            ', newest jar in every folder. The Fabric API column is read from Modrinth.';
        }
      }
      fillFabricApi();
    }).catch(function (error) {
      failReleaseList(tbody, status, 'Could not read the release list (' + error.message + ').');
      fillFabricApi();
    });
  }

  // ---- Fabric API --------------------------------------------------------
  // The downloads page links the mod and every jar it needs in one table. One
  // column is the Fabric API, keyed by Minecraft version and filled in from
  // Modrinth on load, so the newest build for every version is what is linked.

  // Called once the download rows exist, so every Fabric API cell is found.
  function fillFabricApi() {
    var cells = Array.prototype.slice.call(document.querySelectorAll('#release-table td[data-fabric-api]'));
    cells.forEach(function (cell) {
      var mc = cell.getAttribute('data-fabric-api');
      var query = 'https://api.modrinth.com/v2/project/fabric-api/version?loaders=' +
        encodeURIComponent('["fabric"]') + '&game_versions=' + encodeURIComponent('["' + mc + '"]');

      fetch(query, { headers: { Accept: 'application/json' } }).then(function (response) {
        if (!response.ok) throw new Error('HTTP ' + response.status);
        return response.json();
      }).then(function (versions) {
        if (!versions.length) throw new Error('no build');
        versions.sort(function (a, b) { return a.date_published < b.date_published ? 1 : -1; });
        var latest = versions[0];
        var file = (latest.files || []).filter(function (f) { return f.primary; })[0] || (latest.files || [])[0];
        if (!file) throw new Error('no file');
        var link = el('a', null, latest.version_number);
        link.href = file.url;
        link.rel = 'noopener';
        cell.replaceChildren(link);
      }).catch(function () {
        cell.textContent = 'not available';
      });
    });
  }

  document.addEventListener('DOMContentLoaded', function () {
    initTheme();
    initMenu();
    initDownloads();
  });
})();
