// Store screenshots: one caption on top, the app below. render-store.sh opens store.html?set=<set>&shot=<index> per image.
const SETS = {
  "android-phone": {
    width: 1080,
    height: 1920,
    shots: [
      { files: ["android-phone/02-home"], title: "Your library, ready to binge.", sub: "An artwork-first Home for your Jellyfin server." },
      { files: ["android-phone/01-whos-watching"], title: "Who's watching?", sub: "A profile for everyone. Sign in once." },
      { files: ["android-phone/03-movie"], title: "Straight to Play.", sub: "Backdrops, logos and what's next, up front." },
      { layout: "landscape", files: ["android-phone/10-skip-intro"], title: "Skip the intro.", sub: "Skip intro and credits, scrub previews and Chromecast." },
      { layout: "pair", files: ["android-tablet/02-home", "android-fold/13-cover-home"], title: "Tablets and foldables, too.", sub: "Layouts made for every screen you own." },
      { files: ["android-phone/12-theme"], title: "Make it yours.", sub: "Twelve themes, set per profile." },
    ],
  },
  "android-tablet": {
    width: 2560,
    height: 1600,
    shots: [
      { layout: "wide", files: ["android-tablet/02-home"], title: "Your library, ready to binge.", sub: "An artwork-first Home that uses the whole screen." },
      { layout: "wide", files: ["android-tablet/03-movie"], title: "Straight to Play.", sub: "Backdrops, logos and what's next, up front." },
      { layout: "wide", files: ["android-tablet/11-trickplay"], title: "A player that gets out of the way.", sub: "Skip intro and credits, scrub previews and Chromecast." },
      { layout: "wide", files: ["android-tablet/01-whos-watching"], title: "Who's watching?", sub: "A profile for everyone. Sign in once." },
      { layout: "wide-pair", files: ["android-fold/02-home", "android-fold/13-cover-home"], title: "Foldables, too.", sub: "From the cover screen to fully open." },
    ],
  },
  "ios-phone": {
    width: 1320,
    height: 2868,
    shots: [
      { files: ["ios-phone/02-home"], title: "Your library, ready to binge.", sub: "An artwork-first Home for your Jellyfin server." },
      { files: ["ios-phone/01-whos-watching"], title: "Who's watching?", sub: "A profile for everyone. Sign in once." },
      { files: ["ios-phone/03-movie"], title: "Straight to Play.", sub: "Backdrops, logos and what's next, up front." },
      { layout: "landscape", files: ["ios-phone/10-skip-intro"], title: "Skip the intro.", sub: "Skip intro and credits, and plays almost any file." },
      { layout: "pair", files: ["ios-tablet/02-home", "ios-duo/13-cover-home"], title: "iPad and foldables, too.", sub: "Layouts made for every screen you own." },
    ],
  },
  "ios-tablet": {
    width: 2752,
    height: 2064,
    shots: [
      { layout: "wide", files: ["ios-tablet/02-home"], title: "Your library, ready to binge.", sub: "An artwork-first Home that uses the whole screen." },
      { layout: "wide", files: ["ios-tablet/03-movie"], title: "Straight to Play.", sub: "Backdrops, logos and what's next, up front." },
      { layout: "wide", files: ["ios-tablet/10-skip-credits"], title: "Skip the credits.", sub: "Skip intro and credits, and plays almost any file." },
      { layout: "wide", files: ["ios-tablet/01-whos-watching"], title: "Who's watching?", sub: "A profile for everyone. Sign in once." },
      { layout: "wide", files: ["ios-tablet/05-library"], title: "Your whole library.", sub: "Movies, shows and collections, sorted your way." },
    ],
  },
  "ios-duo": {
    width: 2853,
    height: 2007,
    shots: [
      { layout: "wide", files: ["ios-duo/02-home"], title: "Your library, ready to binge.", sub: "An artwork-first Home that uses the whole inner screen." },
      { layout: "wide", files: ["ios-duo/03-movie"], title: "Straight to Play.", sub: "Backdrops, logos and what's next, up front." },
      { layout: "wide", files: ["ios-duo/10-skip-intro"], title: "Skip the intro.", sub: "Skip intro and credits, and plays almost any file." },
      { layout: "wide-pair", files: ["ios-duo/02-home", "ios-duo/13-cover-home"], title: "Made for iPhone Duo.", sub: "From the cover screen to fully open." },
      { layout: "wide", files: ["ios-duo/05-library"], title: "Your whole library.", sub: "Movies, shows and collections, sorted your way." },
    ],
  },
};

function screenshot(name, className) {
  const image = document.createElement("img");
  image.src = `../../docs/images/screenshots/${name}.webp`;
  image.className = `shot ${className}`;
  return image;
}

function render() {
  const params = new URLSearchParams(location.search);
  const set = SETS[params.get("set")];
  const shot = set.shots[Number(params.get("shot"))];
  const layout = shot.layout ?? "portrait";
  const canvas = document.getElementById("canvas");
  const stage = document.getElementById("stage");

  document.documentElement.style.setProperty("--w", `${set.width}px`);
  document.documentElement.style.setProperty("--h", `${set.height}px`);
  canvas.className = `canvas ${layout}`;
  canvas.style.setProperty("--backdrop", `url("../../docs/images/screenshots/${shot.files[0]}.webp")`);
  document.getElementById("title").textContent = shot.title;
  document.getElementById("sub").textContent = shot.sub;
  shot.files.forEach((name, index) => stage.append(screenshot(name, index === 0 ? "main" : "second")));
}

render();
