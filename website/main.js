// 500 Words — scroll reveals and a lazy, in-view-only demo video. No libraries.
(function () {
  var root = document.documentElement;
  var reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var hasIO = 'IntersectionObserver' in window;

  // Fade/slide sections in as they scroll into view.
  if (hasIO && !reduced) {
    root.classList.add('js');
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (e) {
        if (e.isIntersecting) {
          e.target.classList.add('in');
          io.unobserve(e.target);
        }
      });
    }, { rootMargin: '0px 0px -8% 0px', threshold: 0.12 });
    document.querySelectorAll('.reveal').forEach(function (el, i) {
      // Small stagger for siblings that appear together.
      el.style.transitionDelay = (i % 4) * 70 + 'ms';
      io.observe(el);
    });
  }

  // Demo video: only download it when it's about to be seen; play only while visible.
  var video = document.querySelector('.demo-video');
  if (!video) return;
  var playBtn = document.querySelector('.play-btn');
  var loaded = false;

  function load() {
    if (loaded) return;
    loaded = true;
    video.querySelectorAll('source[data-src]').forEach(function (s) { s.src = s.dataset.src; });
    video.load();
  }

  if (reduced) {
    // Respect reduced motion: no autoplay, offer a play button instead.
    playBtn.hidden = false;
    playBtn.addEventListener('click', function () {
      load();
      video.controls = true;
      playBtn.hidden = true;
      video.play();
    });
    return;
  }

  if (!hasIO) { load(); video.autoplay = true; return; }

  new IntersectionObserver(function (entries) {
    entries.forEach(function (e) {
      if (e.isIntersecting) {
        load();
        var p = video.play();
        if (p && p.catch) p.catch(function () { playBtn.hidden = false; });
      } else if (loaded) {
        video.pause();
      }
    });
  }, { rootMargin: '200px 0px', threshold: 0.25 }).observe(video);

  playBtn.addEventListener('click', function () { playBtn.hidden = true; video.play(); });
})();
