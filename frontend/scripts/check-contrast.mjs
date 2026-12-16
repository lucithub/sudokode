#!/usr/bin/env node
/**
 * WCAG 2.1 AA contrast verifier for Sudokode CSS custom-property tokens.
 * Parses :root (Atelier Ink Light) and .dark (Carbon Amber Dark) blocks from
 * frontend/src/styles.css and verifies every foreground/background text pair >= 4.5:1
 * and non-text UI accent pair >= 3.0:1.
 */

import { readFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = dirname(fileURLToPath(import.meta.url));
const stylesPath = resolve(__dirname, '../src/styles.css');
const css = readFileSync(stylesPath, 'utf8');

function extractThemeTokens(source, selector) {
  const escaped = selector.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const blockRegex = new RegExp(`(?:^|\\n)\\s*${escaped}\\s*\\{([\\s\\S]*?)\\n\\}`, 'g');
  const tokens = {};
  let match;

  while ((match = blockRegex.exec(source)) !== null) {
    const body = match[1];
    const propRegex = /(--sk-[a-z0-9-]+)\s*:\s*(#[0-9a-fA-F]{6})\s*;/g;
    let propMatch;
    while ((propMatch = propRegex.exec(body)) !== null) {
      tokens[propMatch[1]] = propMatch[2].toLowerCase();
    }
  }

  return tokens;
}

function relativeLuminance(hex) {
  const channels = [1, 3, 5].map((offset) => {
    const srgb = parseInt(hex.slice(offset, offset + 2), 16) / 255;
    return srgb <= 0.03928 ? srgb / 12.92 : Math.pow((srgb + 0.055) / 1.055, 2.4);
  });
  return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2];
}

function contrastRatio(hexA, hexB) {
  const lumA = relativeLuminance(hexA);
  const lumB = relativeLuminance(hexB);
  const lighter = Math.max(lumA, lumB);
  const darker = Math.min(lumA, lumB);
  return (lighter + 0.05) / (darker + 0.05);
}

const textSurfaces = [
  '--sk-bg-canvas',
  '--sk-bg-surface',
  '--sk-bg-elevated',
  '--sk-bg-selected',
];

const textForegrounds = [
  '--sk-text-primary',
  '--sk-text-muted',
  '--sk-accent-amber-text',
  '--sk-streak-green-text',
  '--sk-success',
  '--sk-danger-text',
];

const uiSurfaces = ['--sk-bg-canvas', '--sk-bg-surface'];
const elevatedUiSurfaces = [
  '--sk-bg-canvas',
  '--sk-bg-surface',
  '--sk-bg-elevated',
  '--sk-bg-selected',
];
const uiAccents = ['--sk-accent-amber', '--sk-streak-green', '--sk-danger'];
const elevatedUiIndicators = ['--sk-focus-ring', '--sk-border-strong'];

const themes = [
  { name: 'Atelier Ink (Light :root)', selector: ':root' },
  { name: 'Carbon Amber (Dark .dark)', selector: '.dark' },
];

const TEXT_MIN = 4.5;
const UI_MIN = 3.0;

let failures = 0;

for (const theme of themes) {
  const tokens = extractThemeTokens(css, theme.selector);
  console.log(`\n=== ${theme.name} ===`);
  console.log('Foreground'.padEnd(26) + 'Background'.padEnd(20) + 'Ratio'.padEnd(10) + 'Req'.padEnd(8) + 'Status');
  console.log('-'.repeat(72));

  const checks = [];

  for (const bg of textSurfaces) {
    for (const fg of textForegrounds) {
      checks.push({ fg, bg, min: TEXT_MIN });
    }
  }

  checks.push({ fg: '--sk-text-on-accent', bg: '--sk-accent-amber', min: TEXT_MIN });

  for (const bg of uiSurfaces) {
    for (const fg of uiAccents) {
      checks.push({ fg, bg, min: UI_MIN });
    }
  }

  for (const bg of elevatedUiSurfaces) {
    for (const fg of elevatedUiIndicators) {
      checks.push({ fg, bg, min: UI_MIN });
    }
  }

  for (const { fg, bg, min } of checks) {
    const fgHex = tokens[fg];
    const bgHex = tokens[bg];

    if (!fgHex || !bgHex) {
      failures++;
      console.log(
        fg.padEnd(26) +
          bg.padEnd(20) +
          'MISSING'.padEnd(10) +
          `${min.toFixed(1)}:1`.padEnd(8) +
          'FAIL (missing token)',
      );
      continue;
    }

    const ratio = contrastRatio(fgHex, bgHex);
    const passed = ratio >= min;
    if (!passed) {
      failures++;
    }

    const level = ratio >= 7 ? 'AAA' : ratio >= 4.5 ? 'AA' : ratio >= 3 ? 'AA-UI' : 'FAIL';
    console.log(
      `${fg} (${fgHex})`.padEnd(36) +
        `${bg} (${bgHex})`.padEnd(30) +
        `${ratio.toFixed(2)}:1`.padEnd(10) +
        `>=${min.toFixed(1)}`.padEnd(8) +
        (passed ? `PASS (${level})` : `FAIL (${level})`),
    );
  }
}

console.log('');
if (failures > 0) {
  console.error(`Contrast verification FAILED with ${failures} violation(s).`);
  process.exit(1);
}

console.log('All foreground/surface and UI accent contrast checks PASSED (WCAG 2.1 AA).');
