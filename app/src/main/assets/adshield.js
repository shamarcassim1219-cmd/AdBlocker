/*
 * AdBlocker in-app browser shield.
 * Injected by BrowserPage; configured through window.__abCfg =
 *   { cosmetic: bool, anti: bool, popups: bool, strong: bool }
 * Every block is idempotent because this file is injected several times per page load.
 */
(function () {
  'use strict';
  var cfg = window.__abCfg || {};

  function safe(fn) { try { fn(); } catch (e) { } }

  // ------------------------------------------------------------------
  // 1) Cosmetic filtering: hide banner / display ad containers
  // ------------------------------------------------------------------
  if (cfg.cosmetic) safe(function () {
    if (document.getElementById('__ab_css')) return;
    var root = document.head || document.documentElement;
    if (!root) return;

    var sel = [
      'ins.adsbygoogle', '.adsbygoogle', '[id^="google_ads_"]', '[id^="div-gpt-ad"]',
      '[id*="google_ads_iframe"]', 'iframe[id^="aswift"]', 'iframe[id^="google_ads"]',
      '[data-ad-slot]', '[data-ad-client]', '[data-google-query-id]', '[data-adunit]',
      'iframe[src*="doubleclick.net"]', 'iframe[src*="googlesyndication.com"]',
      'iframe[src*="adnxs.com"]', 'iframe[src*="/ads/"]', 'iframe[src*="adserver"]',
      'iframe[src*="taboola.com"]', 'iframe[src*="outbrain.com"]', 'iframe[src*="criteo."]',
      'a[href*="doubleclick.net/"]', 'a[href*="googleadservices.com/"]',
      'a[href*="/aclk?"]', 'a[href*="adclick."]',
      '.ad-banner', '.adbanner', '.ad_banner', '.ad-container', '.ad-wrapper', '.ad-wrap',
      '.ad-slot', '.ad-unit', '.ad-box', '.ad-block-wrapper', '.ad-placeholder',
      '.advert', '.advertisement', '.advertising', '.advertise', '.advert-box',
      '.banner-ad', '.banner_ad', '.bannerad', '.banner-ads', '.top-banner-ad',
      '.sticky-ad', '.stickyad', '.floating-ad', '.footer-ad', '.header-ad', '.sidebar-ad',
      '.sponsored-ad', '.sponsored-banner', '.text-ad', '.native-ad', '.dfp-ad', '.gpt-ad',
      '.taboola', '#taboola-below-article', '.OUTBRAIN', '.outbrain-widget', '.mgid',
      '[id^="ad-"]:not(body):not(html)', '[id^="ad_"]:not(body):not(html)',
      '[id$="-ad"]', '[id$="_ad"]', '[id*="banner-ad"]', '[id*="bannerad"]',
      '[class*="advertisement"]', '[class*="adsbox"]', '[class*="ad-banner"]',
      '[class*="banner-ad"]', '[class*="google-ad"]', '[class*="adslot"]', '[class*="ad-slot"]',
      '[aria-label="advertisement" i]', '[aria-label="Ads" i]', '[title="Advertisement" i]'
    ];
    if (cfg.strong) {
      sel = sel.concat([
        '[class^="ad-"]', '[class*=" ad-"]', '[class*="_ad_"]', '[class*="-ad-"]',
        '[class$="-ad"]', '[class$="_ad"]', '[id*="-ad-"]', '[id*="_ad_"]',
        '[class*="sponsor"]', '[id*="sponsor"]', '[class*="promoted"]',
        '[class*="adv-"]', '[id*="adv-"]', '[class*="banner"][class*="top"]',
        'iframe[src*="banner"]', 'iframe[src*="/ad/"]', 'iframe[src*="adv"]',
        'div[data-testid*="ad-" i]', 'div[data-component*="ad" i][data-component*="slot" i]',
        'a[href*="utm_medium=banner"]', 'a[href*="utm_medium=cpc"]'
      ]);
    }
    var st = document.createElement('style');
    st.id = '__ab_css';
    st.textContent = sel.join(',\n') +
      '{display:none !important;visibility:hidden !important;height:0 !important;' +
      'min-height:0 !important;max-height:0 !important;overflow:hidden !important;' +
      'margin:0 !important;padding:0 !important;border:0 !important}';
    root.appendChild(st);
  });

  // ------------------------------------------------------------------
  // 2) Pop-ups: window.open is neutralised
  // ------------------------------------------------------------------
  if (cfg.popups) safe(function () {
    if (window.__abPop) return;
    window.__abPop = true;
    window.open = function () { return null; };
  });

  // ------------------------------------------------------------------
  // 3) Anti-adblock bypass
  // ------------------------------------------------------------------
  if (cfg.anti) safe(function () {
    if (window.__abAnti) return;
    window.__abAnti = true;

    function def(o, k, v) {
      try { Object.defineProperty(o, k, { value: v, writable: true, configurable: true }); } catch (e) { }
    }

    // 3a) A universal no-op object: any property / call returns itself.
    var stub = new Proxy(function () { }, {
      get: function (t, k) {
        if (k === Symbol.toPrimitive) return function () { return ''; };
        if (k === 'then') return undefined;
        return stub;
      },
      apply: function () { return stub; },
      construct: function () { return stub; }
    });

    // Globals that ad scripts normally create and that detectors/tag code expect to exist.
    if (typeof window.googletag === 'undefined') def(window, 'googletag', stub);
    if (typeof window.adsbygoogle === 'undefined') def(window, 'adsbygoogle', { loaded: true, push: function () { } });
    def(window, 'canRunAds', true);
    def(window, 'adBlockDetected', false);
    def(window, 'adblock', false);
    def(window, 'isAdBlockActive', false);
    def(window, 'google_ad_status', 1);

    // 3b) FuckAdBlock / BlockAdBlock style libraries: always report "no adblock".
    var Fake = function () { };
    Fake.prototype = {
      check: function () { return this; },
      setOption: function () { return this; },
      onDetected: function () { return this; },
      onNotDetected: function (fn) { if (typeof fn === 'function') setTimeout(fn, 0); return this; },
      on: function (detected, fn) { if (!detected && typeof fn === 'function') setTimeout(fn, 0); return this; },
      emitEvent: function () { return this; },
      clearEvent: function () { return this; },
      loop: function () { return this; }
    };
    ['FuckAdBlock', 'BlockAdBlock', 'SniffAdBlock'].forEach(function (n) { def(window, n, Fake); });
    ['fuckAdBlock', 'blockAdBlock', 'sniffAdBlock'].forEach(function (n) { def(window, n, new Fake()); });

    // 3c) "Bait" elements: detectors insert an empty <div class="adsbox ..."> and check whether
    //     it was hidden / collapsed. Report such elements as normally visible.
    var baitRe = /(^|[\s_-])(ads?|adsbox|adbanner|ad-banner|ad-placement|ad-zone|textads?|banner_ad|bannerad|pub_\d+x\d+|doubleclick|ad-slot|adslot|ad_box|ad-box|ad-container|adsense|advert|advertisement)([\s_-]|$)/i;
    function isBait(el) {
      try {
        if (!el || el.nodeType !== 1) return false;
        if (el.childElementCount > 0) return false;
        if ((el.textContent || '').trim().length > 0) return false;
        var c = (typeof el.className === 'string' ? el.className : '') + ' ' + (el.id || '');
        return baitRe.test(c);
      } catch (e) { return false; }
    }

    ['offsetHeight', 'offsetWidth', 'clientHeight', 'clientWidth'].forEach(function (p) {
      var proto = HTMLElement.prototype;
      var d = Object.getOwnPropertyDescriptor(proto, p) || Object.getOwnPropertyDescriptor(Element.prototype, p);
      if (!d || !d.get) return;
      Object.defineProperty(proto, p, {
        configurable: true,
        get: function () {
          var v = d.get.call(this);
          if (v === 0 && isBait(this)) return 51;
          return v;
        }
      });
    });

    var dop = Object.getOwnPropertyDescriptor(HTMLElement.prototype, 'offsetParent');
    if (dop && dop.get) {
      Object.defineProperty(HTMLElement.prototype, 'offsetParent', {
        configurable: true,
        get: function () {
          var v = dop.get.call(this);
          if (v === null && isBait(this)) return document.body;
          return v;
        }
      });
    }

    var gcs = window.getComputedStyle;
    window.getComputedStyle = function (el, pseudo) {
      var cs = gcs.call(window, el, pseudo);
      if (!isBait(el)) return cs;
      return new Proxy(cs, {
        get: function (t, k) {
          if (k === 'display') return 'block';
          if (k === 'visibility') return 'visible';
          if (k === 'getPropertyValue') {
            return function (n) {
              if (n === 'display') return 'block';
              if (n === 'visibility') return 'visible';
              return t.getPropertyValue(n);
            };
          }
          var v = t[k];
          return typeof v === 'function' ? v.bind(t) : v;
        }
      });
    };

    // 3d) "Please disable your ad blocker" walls: remove them and unlock scrolling.
    if (window.__abWall) return;
    window.__abWall = true;
    var wallRe = /ad[\s-]?block|ads? blocker|blocking (our |the )?ads|whitelist (us|this site|our site)|adblock detected|(disable|turn off|deactivate|pause) (your |the )?ad/i;

    function unlock() {
      [document.body, document.documentElement].forEach(function (n) {
        if (!n) return;
        var cs = gcs.call(window, n);
        if (cs.overflow === 'hidden' || cs.overflowY === 'hidden') {
          n.style.setProperty('overflow', 'auto', 'important');
          n.style.setProperty('overflow-y', 'auto', 'important');
        }
        if (cs.position === 'fixed' && n === document.body) {
          n.style.setProperty('position', 'static', 'important');
        }
      });
    }

    function scan() {
      if (!document.body) return;
      var t0 = Date.now();
      var list = document.body.querySelectorAll('div,section,aside,dialog,form');
      var n = Math.min(list.length, 4000);
      var removed = false;
      for (var i = 0; i < n; i++) {
        if (Date.now() - t0 > 40) break;
        var el = list[i];
        var txt = el.textContent || '';
        if (txt.length < 20 || txt.length > 1200) continue;
        if (!wallRe.test(txt)) continue;
        var cs = gcs.call(window, el);
        var pos = cs.position;
        var looksModal = el.getAttribute('role') === 'dialog' ||
          /modal|popup|overlay|wall|notice/i.test((el.className || '') + ' ' + (el.id || ''));
        if (pos === 'fixed' || pos === 'absolute' || pos === 'sticky' || looksModal) {
          el.remove();
          removed = true;
        }
      }
      if (removed) {
        // also remove the dark backdrop that usually accompanies the wall
        var all = document.body.querySelectorAll('div,section');
        var m = Math.min(all.length, 4000);
        for (var j = 0; j < m; j++) {
          var b = all[j];
          if ((b.textContent || '').trim().length > 30) continue;
          var bs = gcs.call(window, b);
          if (bs.position !== 'fixed') continue;
          var z = parseInt(bs.zIndex, 10) || 0;
          if (z >= 100 && b.offsetWidth >= window.innerWidth * 0.9 && b.offsetHeight >= window.innerHeight * 0.9) {
            b.remove();
          }
        }
        unlock();
      }
    }

    [800, 2000, 4000, 8000, 15000].forEach(function (ms) { setTimeout(function () { safe(scan); }, ms); });

    if (window.MutationObserver) {
      var timer = null;
      var mo = new MutationObserver(function () {
        if (timer) return;
        timer = setTimeout(function () { timer = null; safe(scan); }, 600);
      });
      var startObs = function () {
        if (!document.body) { setTimeout(startObs, 300); return; }
        mo.observe(document.body, { childList: true, subtree: true });
        setTimeout(function () { mo.disconnect(); }, 60000);
      };
      startObs();
    }
  });
})();
