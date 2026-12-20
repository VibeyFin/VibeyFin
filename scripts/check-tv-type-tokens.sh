set -e
cd "$(dirname "$0")/.."
python3 -I - <<'PY'
import json, re, sys

tokens = json.load(open('design/tokens.json'))
styles = {s['name']: s for group in tokens['type']['groups'] for s in group['styles']}
errors = []

SWIFT_WEIGHTS = {400: 'regular', 600: 'semibold', 700: 'bold', 800: 'heavy'}
KOTLIN_WEIGHTS = {400: 'Normal', 600: 'SemiBold', 700: 'Bold', 800: 'ExtraBold'}
ROLES = ['hero', 'title', 'heading', 'body', 'meta', 'button', 'code']

def px(value):
    return int(value.removesuffix('px'))

def expected(prefix, role):
    token = styles.get('%s-%s' % (prefix, role))
    if token is None:
        errors.append('design/tokens.json has no %s-%s' % (prefix, role))
        return None
    return px(token['fontSize']), px(token['lineHeight']), token['fontWeight']

def check(platform, prefix, source, pattern, weights, weight_of):
    for role in ROLES:
        want = expected(prefix, role)
        found = re.search(pattern % role, source)
        if want is None:
            continue
        if not found:
            errors.append('%s TvType.%s missing' % (platform, role))
            continue
        size, line = int(found.group(1)), int(found.group(2))
        weight = weight_of(found.group(3))
        if (size, line, weight) != (want[0], want[1], weights.get(want[2])):
            errors.append('%s TvType.%s is %s/%s/%s, tokens.json %s-%s is %s/%s/%s' % (
                platform, role, size, line, weight, prefix, role, want[0], want[1], weights.get(want[2])))

check('tvOS', 'tvos', open('tvOS/TvType.swift').read(),
      r'static let %s = TvTextStyle\(size: (\d+), line: (\d+), weight: \.(\w+)\)', SWIFT_WEIGHTS, lambda w: w)
check('Android TV', 'androidtv', open('androidTv/src/main/kotlin/app/vibeyfin/tv/theme/TvType.kt').read(),
      r'val %s: TextStyle = style\((\d+), (\d+), FontWeight\.(\w+)', KOTLIN_WEIGHTS, lambda w: w)

if errors:
    print('\n'.join(errors))
    sys.exit(1)
print('tv type: matches design/tokens.json')
PY
