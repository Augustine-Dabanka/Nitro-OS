import type { WallpaperId } from "./domain";

/**
 * Scenic wallpaper scenes drawn as inline SVG. They are deterministic and
 * dependency-free so the glass surfaces always have a calm, photographic-feeling
 * backdrop in both the Windows app and the browser preview.
 */

function seeded(seed: number): () => number {
  let state = seed % 4294967296;
  return () => {
    state = (state * 1664525 + 1013904223) % 4294967296;
    return state / 4294967296;
  };
}

const STARS = (() => {
  const rand = seeded(20261224);
  const out: string[] = [];
  for (let i = 0; i < 90; i++) {
    const x = Math.round(rand() * 1600);
    const y = Math.round(rand() * 520);
    const r = (0.7 + rand() * 1.5).toFixed(2);
    const o = (0.35 + rand() * 0.6).toFixed(2);
    out.push(`<circle cx="${x}" cy="${y}" r="${r}" fill="#f4f8ff" opacity="${o}"/>`);
  }
  return out.join("");
})();

function forestLayer(
  seed: number,
  baseY: number,
  color: string,
  count: number,
  minH: number,
  maxH: number,
  opacity: number
): string {
  const rand = seeded(seed);
  const parts: string[] = [];
  for (let i = 0; i < count; i++) {
    const x = (i + rand() * 0.8 - 0.4) * (1600 / count);
    const h = minH + rand() * (maxH - minH);
    const w = h * (0.22 + rand() * 0.08);
    const tiers = 3;
    let tree = "";
    for (let t = 0; t < tiers; t++) {
      const topY = baseY - h + (h * 0.42 * t) / tiers * 1.6;
      const tierBase = baseY - h * 0.12 - (h * 0.5 * (tiers - 1 - t)) / tiers;
      const tierW = w * (0.5 + (0.5 * (t + 1)) / tiers);
      tree += `M${(x - tierW).toFixed(1)} ${tierBase.toFixed(1)} L${x.toFixed(1)} ${topY.toFixed(1)} L${(x + tierW).toFixed(1)} ${tierBase.toFixed(1)} Z `;
    }
    parts.push(`<path d="${tree}" fill="${color}" opacity="${opacity}"/>`);
  }
  return parts.join("");
}

function skyline(
  seed: number,
  baseY: number,
  color: string,
  minH: number,
  maxH: number,
  step: number
): string {
  const rand = seeded(seed);
  const parts: string[] = [];
  let x = -20;
  while (x < 1600) {
    const w = step * (0.7 + rand() * 0.9);
    const h = minH + rand() * (maxH - minH);
    let top = baseY - h;
    if (rand() > 0.72) {
      // stepped tower crown
      parts.push(`<rect x="${(x + w * 0.32).toFixed(1)}" y="${(top - 26 - rand() * 20).toFixed(1)}" width="${(w * 0.36).toFixed(1)}" height="30" fill="${color}"/>`);
      if (rand() > 0.5) {
        parts.push(`<rect x="${(x + w * 0.47).toFixed(1)}" y="${(top - 62).toFixed(1)}" width="3" height="44" fill="${color}"/>`);
      }
    }
    parts.push(`<rect x="${x.toFixed(1)}" y="${top.toFixed(1)}" width="${(w + 1).toFixed(1)}" height="${(h + 4).toFixed(1)}" fill="${color}"/>`);
    x += w - 1.5;
  }
  return parts.join("");
}

const SCENES: Record<WallpaperId, string> = {
  dawn: `
  <svg viewBox="0 0 1600 900" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
    <defs>
      <linearGradient id="dawn-sky" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#05162b"/>
        <stop offset="0.34" stop-color="#1c4267"/>
        <stop offset="0.62" stop-color="#a56a81"/>
        <stop offset="0.82" stop-color="#ef9d76"/>
        <stop offset="1" stop-color="#ffd3a0"/>
      </linearGradient>
      <radialGradient id="dawn-glow" cx="0.5" cy="0.5" r="0.5">
        <stop offset="0" stop-color="#fff3cf" stop-opacity="0.96"/>
        <stop offset="0.28" stop-color="#ffbe82" stop-opacity="0.66"/>
        <stop offset="0.62" stop-color="#ff9868" stop-opacity="0.24"/>
        <stop offset="1" stop-color="#ff8f68" stop-opacity="0"/>
      </radialGradient>
      <linearGradient id="dawn-mist" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#ffd9b4" stop-opacity="0"/>
        <stop offset="1" stop-color="#ffe4c6" stop-opacity="0.58"/>
      </linearGradient>
      <linearGradient id="dawn-water" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#ffc08d" stop-opacity="0.5"/>
        <stop offset="1" stop-color="#122a44" stop-opacity="0.1"/>
      </linearGradient>
    </defs>
    <rect width="1600" height="900" fill="url(#dawn-sky)"/>
    <g opacity="0.55" fill="#ffe1c0">
      <ellipse cx="380" cy="270" rx="230" ry="16" opacity="0.32"/>
      <ellipse cx="620" cy="318" rx="150" ry="11" opacity="0.26"/>
      <ellipse cx="1290" cy="250" rx="200" ry="14" opacity="0.24"/>
    </g>
    <circle cx="1090" cy="620" r="380" fill="url(#dawn-glow)"/>
    <circle cx="1090" cy="620" r="62" fill="#fff2cc"/>
    <path d="M0 606 C 150 548 280 590 420 576 C 560 562 648 512 770 532 C 890 552 972 606 1110 616 C 1250 626 1388 566 1600 596 V900 H0 Z" fill="#44638a" opacity="0.72"/>
    <path d="M0 690 C 140 640 262 676 384 642 C 524 602 606 552 744 594 C 866 630 984 696 1124 686 C 1264 676 1444 636 1600 666 V900 H0 Z" fill="#213f60"/>
    <rect y="560" width="1600" height="220" fill="url(#dawn-mist)" opacity="0.5"/>
    <path d="M0 786 C 180 736 300 758 460 726 C 600 698 704 736 864 766 C 1024 796 1184 746 1344 756 C 1464 764 1544 786 1600 776 V900 H0 Z" fill="#0c1e34"/>
    <ellipse cx="1090" cy="850" rx="230" ry="70" fill="url(#dawn-water)"/>
    <path d="M0 900 C 260 836 520 866 760 884 C 980 900 1220 858 1600 846 V900 Z" fill="#071322"/>
    <g fill="#071322">
      <path d="M180 792 L196 700 L212 792 Z M198 792 L214 676 L230 792 Z M214 792 L226 712 L240 792 Z"/>
      <path d="M1330 770 L1346 690 L1362 770 Z M1348 770 L1362 672 L1378 770 Z M1376 770 L1388 700 L1400 770 Z"/>
    </g>
  </svg>`,

  coast: `
  <svg viewBox="0 0 1600 900" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
    <defs>
      <linearGradient id="coast-sky" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#0a2a45"/>
        <stop offset="0.45" stop-color="#2f7288"/>
        <stop offset="0.74" stop-color="#e7b183"/>
        <stop offset="1" stop-color="#ffd7a4"/>
      </linearGradient>
      <radialGradient id="coast-glow" cx="0.5" cy="0.5" r="0.5">
        <stop offset="0" stop-color="#fff7d8" stop-opacity="0.98"/>
        <stop offset="0.25" stop-color="#ffd28f" stop-opacity="0.62"/>
        <stop offset="0.6" stop-color="#ffb97f" stop-opacity="0.22"/>
        <stop offset="1" stop-color="#ffb97f" stop-opacity="0"/>
      </radialGradient>
      <linearGradient id="coast-sea" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#3d8d98"/>
        <stop offset="0.35" stop-color="#1d6377"/>
        <stop offset="1" stop-color="#072339"/>
      </linearGradient>
      <linearGradient id="coast-shimmer" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#ffe2b0" stop-opacity="0.85"/>
        <stop offset="1" stop-color="#ffd08e" stop-opacity="0"/>
      </linearGradient>
      <linearGradient id="coast-cliff" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0" stop-color="#12374a"/>
        <stop offset="1" stop-color="#081d2c"/>
      </linearGradient>
    </defs>
    <rect width="1600" height="560" fill="url(#coast-sky)"/>
    <circle cx="1130" cy="518" r="360" fill="url(#coast-glow)"/>
    <circle cx="1130" cy="512" r="54" fill="#fff4d2"/>
    <g fill="#ffe6c4" opacity="0.5">
      <ellipse cx="430" cy="212" rx="250" ry="18" opacity="0.35"/>
      <ellipse cx="700" cy="266" rx="170" ry="12" opacity="0.28"/>
      <ellipse cx="1320" cy="190" rx="190" ry="13" opacity="0.26"/>
    </g>
    <path d="M0 560 H1600 V560 H0 Z" fill="#0b2e45"/>
    <rect y="560" width="1600" height="340" fill="url(#coast-sea)"/>
    <path d="M960 560 C 1040 610 1210 610 1300 560 Z" fill="url(#coast-shimmer)" opacity="0.5"/>
    <g fill="url(#coast-shimmer)">
      <ellipse cx="1130" cy="600" rx="130" ry="12" opacity="0.7"/>
      <ellipse cx="1108" cy="648" rx="86" ry="8" opacity="0.5"/>
      <ellipse cx="1150" cy="704" rx="110" ry="9" opacity="0.36"/>
      <ellipse cx="1096" cy="772" rx="70" ry="7" opacity="0.26"/>
      <ellipse cx="1176" cy="836" rx="96" ry="8" opacity="0.2"/>
    </g>
    <path d="M0 560 V 380 C 120 392 210 432 310 470 C 400 504 470 528 560 560 Z" fill="url(#coast-cliff)"/>
    <path d="M0 560 V 430 C 96 440 170 474 250 504 C 320 530 370 544 420 560 Z" fill="#0a2434" opacity="0.9"/>
    <g fill="#f7d7a8" opacity="0.55">
      <path d="M330 562 C 470 552 560 558 700 566 C 780 570 840 568 900 562 C 800 578 620 580 470 574 C 410 572 360 570 330 562 Z"/>
      <path d="M240 618 C 420 606 600 614 820 624 C 900 628 960 624 1040 618 C 880 640 520 644 240 618 Z" opacity="0.7"/>
      <path d="M720 690 C 860 680 1040 686 1260 696 C 1360 700 1440 696 1520 690 C 1320 712 960 716 720 690 Z" opacity="0.5"/>
      <path d="M160 748 C 360 738 560 744 780 754 C 620 768 340 768 160 748 Z" opacity="0.4"/>
    </g>
    <path d="M1290 560 L1306 470 L1322 560 Z M1312 560 L1328 452 L1344 560 Z" fill="#0e2c3d" opacity="0.85"/>
    <ellipse cx="1318" cy="574" rx="46" ry="7" fill="#0b2636" opacity="0.8"/>
  </svg>`,

  aurora: `
  <svg viewBox="0 0 1600 900" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
    <defs>
      <linearGradient id="aurora-sky" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#030915"/>
        <stop offset="0.42" stop-color="#0a1c33"/>
        <stop offset="0.78" stop-color="#143350"/>
        <stop offset="1" stop-color="#1d4864"/>
      </linearGradient>
      <linearGradient id="aurora-ribbon-a" x1="0" y1="0" x2="1" y2="0">
        <stop offset="0" stop-color="#37e6a4" stop-opacity="0"/>
        <stop offset="0.25" stop-color="#55f2b4" stop-opacity="0.85"/>
        <stop offset="0.6" stop-color="#6fe0f0" stop-opacity="0.6"/>
        <stop offset="1" stop-color="#8e7bff" stop-opacity="0"/>
      </linearGradient>
      <linearGradient id="aurora-ribbon-b" x1="0" y1="0" x2="1" y2="0">
        <stop offset="0" stop-color="#7a5cff" stop-opacity="0"/>
        <stop offset="0.4" stop-color="#9a7bff" stop-opacity="0.62"/>
        <stop offset="0.75" stop-color="#48e5c2" stop-opacity="0.45"/>
        <stop offset="1" stop-color="#48e5c2" stop-opacity="0"/>
      </linearGradient>
      <filter id="aurora-blur" x="-20%" y="-40%" width="140%" height="180%">
        <feGaussianBlur stdDeviation="30"/>
      </filter>
      <linearGradient id="aurora-snow" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#d7ecff" stop-opacity="0.85"/>
        <stop offset="0.5" stop-color="#5b8db3" stop-opacity="0.55"/>
        <stop offset="1" stop-color="#0e2138"/>
      </linearGradient>
      <linearGradient id="aurora-ice" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#55f2b4" stop-opacity="0.28"/>
        <stop offset="1" stop-color="#55f2b4" stop-opacity="0"/>
      </linearGradient>
    </defs>
    <rect width="1600" height="900" fill="url(#aurora-sky)"/>
    ${STARS}
    <g filter="url(#aurora-blur)" fill="none" stroke-linecap="round">
      <path d="M-80 420 C 240 170 470 460 730 250 C 960 64 1190 290 1700 130" stroke="url(#aurora-ribbon-a)" stroke-width="86" opacity="0.8"/>
      <path d="M-60 260 C 280 430 560 150 860 330 C 1110 480 1350 220 1680 330" stroke="url(#aurora-ribbon-b)" stroke-width="62" opacity="0.7"/>
      <path d="M120 90 C 420 40 660 250 980 120 C 1240 20 1420 180 1640 80" stroke="url(#aurora-ribbon-a)" stroke-width="40" opacity="0.42"/>
      <path d="M-40 520 C 300 420 560 600 940 470 C 1240 370 1440 500 1660 430" stroke="#4fe6bc" stroke-width="34" opacity="0.25"/>
    </g>
    <g opacity="0.6" fill="#9edcff">
      <path d="M0 640 L 190 548 L 300 590 L 470 500 L 610 580 L 760 528 L 930 604 L 1080 542 L 1230 610 L 1400 520 L 1600 600 V900 H0 Z" fill="#23435f"/>
      <path d="M0 690 L 190 610 L 300 650 L 470 566 L 610 642 L 760 592 L 930 664 L 1080 606 L 1230 668 L 1400 584 L 1600 660 V900 H0 Z" fill="url(#aurora-snow)"/>
    </g>
    <path d="M0 760 C 240 706 420 738 620 724 C 820 710 980 742 1180 728 C 1360 716 1480 736 1600 720 V900 H0 Z" fill="#0b1a2c"/>
    <ellipse cx="800" cy="856" rx="820" ry="120" fill="url(#aurora-ice)"/>
    <path d="M0 836 C 280 800 560 824 840 838 C 1120 852 1360 818 1600 806 V900 H0 Z" fill="#06111f"/>
  </svg>`,

  dusk: `
  <svg viewBox="0 0 1600 900" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
    <defs>
      <linearGradient id="dusk-sky" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#0a0e26"/>
        <stop offset="0.36" stop-color="#2f2554"/>
        <stop offset="0.62" stop-color="#8c4563"/>
        <stop offset="0.82" stop-color="#dc7a63"/>
        <stop offset="1" stop-color="#f5b277"/>
      </linearGradient>
      <radialGradient id="dusk-glow" cx="0.5" cy="0.5" r="0.5">
        <stop offset="0" stop-color="#ffe3ae" stop-opacity="0.88"/>
        <stop offset="0.35" stop-color="#ff9d72" stop-opacity="0.42"/>
        <stop offset="1" stop-color="#ff8a6a" stop-opacity="0"/>
      </radialGradient>
      <pattern id="dusk-windows" width="22" height="26" patternUnits="userSpaceOnUse">
        <rect x="4" y="6" width="5" height="8" rx="1" fill="#ffd58a" opacity="0.82"/>
        <rect x="13" y="6" width="5" height="8" rx="1" fill="#ffd58a" opacity="0.22"/>
      </pattern>
      <pattern id="dusk-windows-b" width="18" height="24" patternUnits="userSpaceOnUse">
        <rect x="4" y="6" width="4" height="7" rx="1" fill="#ffdf9f" opacity="0.7"/>
        <rect x="11" y="6" width="4" height="7" rx="1" fill="#9fd3ff" opacity="0.25"/>
      </pattern>
      <linearGradient id="dusk-street" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#ffb17a" stop-opacity="0.35"/>
        <stop offset="1" stop-color="#0a0d1f" stop-opacity="0.2"/>
      </linearGradient>
      <linearGradient id="dusk-river" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#1c1735"/>
        <stop offset="1" stop-color="#080b1a"/>
      </linearGradient>
    </defs>
    <rect width="1600" height="900" fill="url(#dusk-sky)"/>
    <circle cx="1140" cy="600" r="360" fill="url(#dusk-glow)"/>
    <circle cx="1140" cy="598" r="46" fill="#ffdba0"/>
    <g fill="#ffd9b8" opacity="0.35">
      <ellipse cx="380" cy="330" rx="260" ry="18"/>
      <ellipse cx="690" cy="380" rx="180" ry="12" opacity="0.8"/>
      <ellipse cx="1320" cy="330" rx="170" ry="13" opacity="0.7"/>
    </g>
    ${skyline(77, 640, "#3a2a55", 80, 280, 78)}
    ${skyline(31, 670, "#221b3e", 110, 340, 92)}
    <rect y="360" width="1600" height="310" fill="url(#dusk-windows)" opacity="0.55"/>
    ${skyline(19, 740, "#0e1024", 170, 420, 112)}
    <rect y="430" width="1600" height="310" fill="url(#dusk-windows-b)" opacity="0.5"/>
    <rect y="740" width="1600" height="160" fill="url(#dusk-river)"/>
    <g opacity="0.5">
      <ellipse cx="1140" cy="820" rx="300" ry="60" fill="url(#dusk-glow)" opacity="0.5"/>
      <rect x="240" y="770" width="5" height="70" fill="#ffbf7a" opacity="0.4"/>
      <rect x="520" y="760" width="5" height="100" fill="#ffbf7a" opacity="0.35"/>
      <rect x="840" y="778" width="6" height="82" fill="#9fd3ff" opacity="0.28"/>
      <rect x="1400" y="762" width="5" height="104" fill="#ffbf7a" opacity="0.32"/>
    </g>
    <rect y="742" width="1600" height="158" fill="url(#dusk-street)"/>
    <path d="M0 838 C 240 822 480 832 720 842 C 980 852 1240 828 1600 816 V900 H0 Z" fill="#070a16"/>
  </svg>`,

  forest: `
  <svg viewBox="0 0 1600 900" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
    <defs>
      <linearGradient id="forest-sky" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#0a2019"/>
        <stop offset="0.4" stop-color="#1d4836"/>
        <stop offset="0.72" stop-color="#6f9e6a"/>
        <stop offset="1" stop-color="#d8d49a"/>
      </linearGradient>
      <radialGradient id="forest-sun" cx="0.5" cy="0.5" r="0.5">
        <stop offset="0" stop-color="#fff6cd" stop-opacity="0.96"/>
        <stop offset="0.3" stop-color="#f7e39d" stop-opacity="0.5"/>
        <stop offset="1" stop-color="#f7e39d" stop-opacity="0"/>
      </radialGradient>
      <linearGradient id="forest-ray" x1="1" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#fff6c9" stop-opacity="0.48"/>
        <stop offset="1" stop-color="#fff6c9" stop-opacity="0"/>
      </linearGradient>
      <linearGradient id="forest-mist" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0" stop-color="#dfe5b6" stop-opacity="0"/>
        <stop offset="0.6" stop-color="#dfe5b6" stop-opacity="0.42"/>
        <stop offset="1" stop-color="#cfd8a8" stop-opacity="0.1"/>
      </linearGradient>
    </defs>
    <rect width="1600" height="900" fill="url(#forest-sky)"/>
    <circle cx="1240" cy="230" r="420" fill="url(#forest-sun)"/>
    <g opacity="0.75">
      <path d="M1290 160 L 520 900 L 760 900 L 1330 190 Z" fill="url(#forest-ray)"/>
      <path d="M1370 220 L 900 900 L 1080 900 L 1420 250 Z" fill="url(#forest-ray)" opacity="0.8"/>
      <path d="M1200 120 L 180 900 L 360 900 L 1260 150 Z" fill="url(#forest-ray)" opacity="0.6"/>
    </g>
    <path d="M0 640 C 240 588 460 610 700 590 C 940 570 1140 600 1360 580 C 1460 572 1540 580 1600 588 V900 H0 Z" fill="#3d6f5c" opacity="0.7"/>
    ${forestLayer(11, 760, "#2c5948", 17, 180, 300, 0.85)}
    <rect y="560" width="1600" height="260" fill="url(#forest-mist)"/>
    ${forestLayer(29, 840, "#173a2e", 14, 240, 380, 0.95)}
    <rect y="700" width="1600" height="200" fill="url(#forest-mist)" opacity="0.4"/>
    ${forestLayer(53, 960, "#081d17", 12, 300, 470, 1)}
    <path d="M0 860 C 280 828 560 850 840 864 C 1120 878 1360 846 1600 832 V900 H0 Z" fill="#06140f"/>
  </svg>`,
};

export function sceneSvg(id: WallpaperId): string {
  return SCENES[id] ?? SCENES.dawn;
}

export function sceneDataUri(id: WallpaperId): string {
  return `url("data:image/svg+xml,${encodeURIComponent(sceneSvg(id))}")`;
}
