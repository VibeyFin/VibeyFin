// Reveals sections as they scroll into view and marks the top bar once the page has scrolled.
const REVEAL_SELECTOR = ".highlight, .screens, .stores, .features h2, .features li, .get";
const STAGGER_MS      = 70;

const topbar = document.querySelector(".topbar");

function revealOnce(entries, observer) {
  for (const entry of entries) {
    if (!entry.isIntersecting) continue;
    entry.target.classList.add("in");
    observer.unobserve(entry.target);
  }
}

function prepareReveals() {
  const observer = new IntersectionObserver(revealOnce, { rootMargin: "0px 0px -10% 0px", threshold: 0.12 });

  document.querySelectorAll(".features li").forEach((card, index) => {
    card.style.setProperty("--delay", `${(index % 4) * STAGGER_MS}ms`);
  });
  for (const element of document.querySelectorAll(REVEAL_SELECTOR)) {
    element.classList.add("reveal");
    observer.observe(element);
  }
}

function markScrolled() {
  topbar.classList.toggle("scrolled", window.scrollY > 8);
}

if ("IntersectionObserver" in window) prepareReveals();
markScrolled();
window.addEventListener("scroll", markScrolled, { passive: true });
