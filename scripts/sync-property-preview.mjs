import { readFileSync, writeFileSync } from 'node:fs';
const html = readFileSync(new URL('../webApp/src/webMain/resources/property-preview.html', import.meta.url), 'utf8');
const android = new URL('../shared/src/androidMain/kotlin/com/homeapp/features/property/PropertyPreview.android.kt', import.meta.url);
const source = readFileSync(android, 'utf8');
if (html.includes('"""') || html.includes('$')) throw new Error('Escape Kotlin raw string delimiters before embedding this document');
writeFileSync(android, source.slice(0, source.indexOf('private val propertyPreviewHtml =')) + 'private val propertyPreviewHtml = """' + html.replace('id="back"', 'id="back" hidden style="display:none"') + '"""\n');
