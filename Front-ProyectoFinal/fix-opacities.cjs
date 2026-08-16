const fs = require('fs');
const path = require('path');
function walk(dir) {
  let results = [];
  const list = fs.readdirSync(dir);
  list.forEach(file => {
    file = path.resolve(dir, file);
    const stat = fs.statSync(file);
    if (stat && stat.isDirectory()) {
      results = results.concat(walk(file));
    } else {
      if (file.endsWith('.tsx') || file.endsWith('.ts')) results.push(file);
    }
  });
  return results;
}
const files = walk('./src');
let changedCount = 0;
files.forEach(file => {
  let content = fs.readFileSync(file, 'utf8');
  let original = content;
  
  // Find cases like `${colors.primary}15` and replace with `color-mix(in srgb, ${colors.primary} 8%, transparent)` (15 hex is 21 decimal, approx 8%, but wait, hex 15 is 21 out of 255 which is 8%. Wait, hex 15 is 1 * 16 + 5 = 21. 21 / 255 = 8.23%.)
  content = content.replace(/\$\{colors\.([a-zA-Z]+)\}([0-9a-fA-F]{2})/g, (match, colorName, hex) => {
    let pct = Math.round(parseInt(hex, 16) / 2.55);
    return `color-mix(in srgb, \${colors.${colorName}} ${pct}%, transparent)`;
  });

  if (content !== original) {
    fs.writeFileSync(file, content, 'utf8');
    changedCount++;
  }
});
console.log('Fixed opacity concatenations in ' + changedCount + ' files');
