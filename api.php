<?php
/**
 * Kora Live API (كورة لايف)
 * Single-file PHP API for both index.html (Web) and the Android app.
 *
 * Endpoints:
 *   GET api.php?action=health
 *   GET api.php?action=channels
 *   GET api.php?action=m3u
 *   GET api.php?action=matches&source=https://www.yallashoot.com
 *   GET api.php?action=proxy&url=https://.../stream.m3u8
 */

declare(strict_types=1);

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Accept');

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'OPTIONS') {
    http_response_code(204);
    exit;
}

const DEFAULT_MATCH_SOURCE = 'https://www.yallashoot.com';

const BASE_M3U = <<<'M3U'
#EXTM3U
#EXTINF:-1 tvg-id="premier_sports" tvg-name="Premier Sports" group-title="Sport",Premier Sports
http://edge01.cdn.omxx.net/live/en/uk/unit/premier_sports/tracks-v1a1/mono.ts.m3u8
#EXTINF:-1 tvg-id="bein1" tvg-name="beIN SPORTS 1" group-title="Sport",beIN SPORTS 1
http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sports_fhd/tracks-v1a1/mono.ts.m3u8
#EXTINF:-1 tvg-id="bein2" tvg-name="beIN SPORTS 2" group-title="Sport",beIN SPORTS 2
http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sport_2_fhd/tracks-v1a1/mono.ts.m3u8
#EXTINF:-1 tvg-id="bein3" tvg-name="beIN SPORTS 3" group-title="Sport",beIN SPORTS 3
http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sport_3_fhd/tracks-v1a1/mono.ts.m3u8
#EXTINF:-1 tvg-id="bein4" tvg-name="beIN SPORTS 4" group-title="Sport",beIN SPORTS 4
http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sport_4_fhd/tracks-v1a1/mono.ts.m3u8
#EXTINF:-1 tvg-id="bein5" tvg-name="beIN SPORTS 5" group-title="Sport",beIN SPORTS 5
http://edge01.cdn.omxx.net/live/ar/qa/bein/bein_sport_5_fhd/tracks-v1a1/mono.ts.m3u8
#EXTINF:-1 tvg-id="bein6" tvg-name="beIN SPORTS 6" group-title="Sport",beIN SPORTS 6
http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sport_6_fhd/tracks-v1a1/mono.ts.m3u8
#EXTINF:-1 tvg-id="bein7" tvg-name="beIN SPORTS 7" group-title="Sport",beIN SPORTS 7
http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sport_7_fhd/tracks-v1a1/mono.ts.m3u8
#EXTINF:-1 tvg-id="bein8" tvg-name="beIN SPORTS 8" group-title="Sport",beIN SPORTS 8
http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sport_8_fhd/tracks-v1a1/mono.ts.m3u8
#EXTINF:-1 tvg-id="bein9" tvg-name="beIN SPORTS 9" group-title="Sport",beIN SPORTS 9
http://edge02.cdn.omxx.net/live/ar/qa/bein/bein_sport_9_fhd/tracks-v1a1/mono.ts.m3u8
M3U;

function jsonResponse(array $payload, int $status = 200): void
{
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES | JSON_PRETTY_PRINT);
    exit;
}

function isPublicSafeUrl(string $url): bool
{
    $parts = parse_url($url);
    if (!$parts || empty($parts['scheme']) || empty($parts['host'])) {
        return false;
    }
    $scheme = strtolower($parts['scheme']);
    if ($scheme !== 'http' && $scheme !== 'https') {
        return false;
    }
    $host = strtolower($parts['host']);
    if ($host === 'localhost' || str_ends_with($host, '.local') || str_ends_with($host, '.internal')) {
        return false;
    }

    // Resolve host and block private/reserved/loopback/metadata IP ranges (SSRF protection)
    if (filter_var($host, FILTER_VALIDATE_IP)) {
        return filter_var($host, FILTER_VALIDATE_IP, FILTER_FLAG_NO_PRIV_RANGE | FILTER_FLAG_NO_RES_RANGE) !== false;
    }

    $ips = @gethostbynamel($host);
    if (!$ips || count($ips) === 0) {
        return false;
    }
    foreach ($ips as $ip) {
        if (filter_var($ip, FILTER_VALIDATE_IP, FILTER_FLAG_NO_PRIV_RANGE | FILTER_FLAG_NO_RES_RANGE) === false) {
            return false;
        }
    }
    return true;
}

function httpFetch(string $url, int $timeoutSec = 15, int $maxBytes = 5242880): array
{
    if (!isPublicSafeUrl($url)) {
        return ['ok' => false, 'code' => 400, 'error' => 'Invalid or blocked URL', 'body' => '', 'contentType' => ''];
    }

    if (function_exists('curl_init')) {
        $ch = curl_init($url);
        $body = '';
        curl_setopt_array($ch, [
            CURLOPT_RETURNTRANSFER => false,
            CURLOPT_FOLLOWLOCATION => true,
            CURLOPT_MAXREDIRS => 4,
            CURLOPT_CONNECTTIMEOUT => 10,
            CURLOPT_TIMEOUT => $timeoutSec,
            CURLOPT_SSL_VERIFYPEER => true,
            CURLOPT_USERAGENT => 'Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36',
            CURLOPT_HTTPHEADER => [
                'Accept: */*',
                'Accept-Language: ar,en-US;q=0.9,en;q=0.8',
            ],
            CURLOPT_WRITEFUNCTION => static function ($handle, string $chunk) use (&$body, $maxBytes): int {
                if (strlen($body) + strlen($chunk) > $maxBytes) {
                    return 0;
                }
                $body .= $chunk;
                return strlen($chunk);
            },
        ]);
        curl_exec($ch);
        $code = (int) curl_getinfo($ch, CURLINFO_HTTP_CODE);
        $contentType = (string) curl_getinfo($ch, CURLINFO_CONTENT_TYPE);
        $err = curl_error($ch);
        curl_close($ch);

        if ($err !== '' && $body === '') {
            return ['ok' => false, 'code' => $code ?: 502, 'error' => $err, 'body' => '', 'contentType' => $contentType];
        }
        return [
            'ok' => $code >= 200 && $code < 400,
            'code' => $code,
            'error' => $code >= 400 ? "HTTP $code" : '',
            'body' => $body,
            'contentType' => $contentType,
        ];
    }

    $ctx = stream_context_create([
        'http' => [
            'timeout' => $timeoutSec,
            'header' => "User-Agent: Mozilla/5.0 (Android 14) KoraLive/1.0\r\n",
        ],
    ]);
    $raw = @file_get_contents($url, false, $ctx, 0, $maxBytes);
    if ($raw === false) {
        return ['ok' => false, 'code' => 502, 'error' => 'Failed to fetch remote URL', 'body' => '', 'contentType' => ''];
    }
    return ['ok' => true, 'code' => 200, 'error' => '', 'body' => $raw, 'contentType' => ''];
}

function parseM3uChannels(string $raw): array
{
    $lines = preg_split('/\r?\n/', $raw) ?: [];
    $channels = [];
    $pendingName = null;
    $pendingId = null;
    $pendingGroup = null;

    foreach ($lines as $line) {
        $line = trim($line);
        if ($line === '' || stripos($line, '#EXTM3U') === 0) {
            continue;
        }
        if (stripos($line, '#EXTINF:') === 0) {
            $commaPos = strpos($line, ',');
            $header = $commaPos !== false ? substr($line, 0, $commaPos) : $line;
            $namePart = $commaPos !== false ? trim(substr($line, $commaPos + 1)) : '';
            $attrs = [];
            if (preg_match_all('/([a-zA-Z0-9_-]+)="([^"]*)"/', $header, $matches, PREG_SET_ORDER)) {
                foreach ($matches as $m) {
                    $attrs[strtolower($m[1])] = $m[2];
                }
            }
            $pendingName = $namePart !== '' ? $namePart : ($attrs['tvg-name'] ?? 'قناة مباشرة');
            $pendingId = $attrs['tvg-id'] ?? null;
            $pendingGroup = $attrs['group-title'] ?? null;
        } elseif ($line[0] !== '#') {
            if (preg_match('/^https?:\/\//i', $line) && $pendingName !== null) {
                $hay = strtolower(($pendingGroup ?? '') . ' ' . $pendingName);
                $isSport = str_contains($hay, 'sport') || str_contains($hay, 'bein') || str_contains($hay, 'premier');
                $slug = trim((string) preg_replace('/[^a-z0-9\x{0600}-\x{06FF}]+/u', '_', strtolower($pendingName)), '_');
                $channels[] = [
                    'id' => $pendingId ?: (($slug !== '' ? $slug : 'ch') . '_' . count($channels)),
                    'name' => $pendingName,
                    'group' => $isSport ? 'SPORT' : 'OTHER',
                    'groupLabel' => $pendingGroup ?: ($isSport ? 'القنوات الرياضية' : 'قنوات أخرى'),
                    'streamUrl' => $line,
                ];
            }
            $pendingName = null;
            $pendingId = null;
            $pendingGroup = null;
        }
    }
    return $channels;
}

function getChannelsM3uText(): string
{
    $localFile = __DIR__ . '/channels.m3u';
    if (is_file($localFile) && is_readable($localFile)) {
        $text = @file_get_contents($localFile);
        if (is_string($text) && trim($text) !== '') {
            return $text;
        }
    }
    return BASE_M3U;
}

function parseYallaShootMatches(string $html): array
{
    if (trim($html) === '' || !class_exists('DOMDocument')) {
        return [];
    }

    libxml_use_internal_errors(true);
    $dom = new DOMDocument();
    @$dom->loadHTML('<?xml encoding="utf-8" ?>' . $html);
    libxml_clear_errors();

    $xpath = new DOMXPath($dom);
    $cards = $xpath->query('//*[contains(@class,"AY_Match") or contains(@class,"match-card") or contains(@class,"match-item") or contains(@class,"match-box")]');
    if (!$cards || $cards->length === 0) {
        return [];
    }

    $matches = [];
    $idx = 0;
    foreach ($cards as $card) {
        $home = firstNodeText($xpath, $card, [
            './/*[contains(@class,"TM1")]//*[contains(@class,"TM_Name")]',
            './/*[contains(@class,"home-team")]',
            './/*[contains(@class,"team-a")]',
        ]);
        $away = firstNodeText($xpath, $card, [
            './/*[contains(@class,"TM2")]//*[contains(@class,"TM_Name")]',
            './/*[contains(@class,"away-team")]',
            './/*[contains(@class,"team-b")]',
        ]);
        if ($home === '' || $away === '') {
            continue;
        }

        $statusText = firstNodeText($xpath, $card, [
            './/*[contains(@class,"MT_Stat")]',
            './/*[contains(@class,"match-status")]',
        ]);
        $timeText = firstNodeText($xpath, $card, [
            './/*[contains(@class,"MT_Time")]',
            './/*[contains(@class,"time")]',
        ]);
        $scoreRaw = firstNodeText($xpath, $card, [
            './/*[contains(@class,"MT_Result")]',
            './/*[contains(@class,"result")]',
        ]);
        $league = firstNodeText($xpath, $card, [
            './/*[contains(@class,"MT_League")]',
            './/*[contains(@class,"league-name")]',
        ]) ?: 'مباراة اليوم';

        $cardClass = $card instanceof DOMElement ? $card->getAttribute('class') : '';
        $combined = strtolower("$cardClass $statusText $timeText");
        $status = 'UPCOMING';
        if (str_contains($combined, 'live') || str_contains($combined, 'مباشر') || str_contains($combined, 'جاري') || str_contains($combined, 'الآن')) {
            $status = 'LIVE';
        } elseif (str_contains($combined, 'finished') || str_contains($combined, 'انتهت') || str_contains($combined, 'ft')) {
            $status = 'FINISHED';
        }

        $streamUrl = null;
        $outerHtml = $dom->saveHTML($card);
        if (is_string($outerHtml) && preg_match('/https?:\/\/[^\s"\'<>]+\.m3u8[^\s"\'<>]*/i', $outerHtml, $m)) {
            $streamUrl = $m[0];
        }

        $matches[] = [
            'id' => 'ys_' . $idx++,
            'home' => $home,
            'away' => $away,
            'league' => $league,
            'status' => $status,
            'timeOrMinute' => $statusText !== '' ? $statusText : ($timeText !== '' ? $timeText : 'اليوم'),
            'scoreText' => $scoreRaw !== '' ? $scoreRaw : ($timeText !== '' ? $timeText : 'VS'),
            'streamUrl' => $streamUrl,
        ];
    }
    return $matches;
}

function firstNodeText(DOMXPath $xpath, DOMNode $context, array $queries): string
{
    foreach ($queries as $q) {
        $nodes = $xpath->query($q, $context);
        if ($nodes && $nodes->length > 0) {
            $txt = trim((string) preg_replace('/\s+/', ' ', $nodes->item(0)->textContent));
            if ($txt !== '') {
                return $txt;
            }
        }
    }
    return '';
}

function resolveUrl(string $base, string $relative): string
{
    if (preg_match('/^https?:\/\//i', $relative)) {
        return $relative;
    }
    $parts = parse_url($base);
    if (!$parts || empty($parts['scheme']) || empty($parts['host'])) {
        return $relative;
    }
    $origin = $parts['scheme'] . '://' . $parts['host'] . (isset($parts['port']) ? ':' . $parts['port'] : '');
    if (str_starts_with($relative, '//')) {
        return $parts['scheme'] . ':' . $relative;
    }
    if (str_starts_with($relative, '/')) {
        return $origin . $relative;
    }
    $path = $parts['path'] ?? '/';
    $dir = rtrim(substr($path, 0, (int) strrpos($path, '/') + 1), '/');
    return $origin . ($dir !== '' ? $dir : '') . '/' . $relative;
}

$action = strtolower(trim((string) ($_GET['action'] ?? 'health')));

switch ($action) {
    case 'health':
        $channels = parseM3uChannels(getChannelsM3uText());
        jsonResponse([
            'ok' => true,
            'app' => 'كورة لايف',
            'channelsCount' => count($channels),
            'endpoints' => [
                'channels' => '?action=channels',
                'm3u' => '?action=m3u',
                'matches' => '?action=matches&source=' . DEFAULT_MATCH_SOURCE,
                'proxy' => '?action=proxy&url=https://.../stream.m3u8',
            ],
        ]);
        break;

    case 'm3u':
        header('Content-Type: application/x-mpegurl; charset=utf-8');
        header('Content-Disposition: inline; filename="channels.m3u"');
        echo getChannelsM3uText();
        exit;

    case 'channels':
        $channels = parseM3uChannels(getChannelsM3uText());
        jsonResponse([
            'ok' => true,
            'count' => count($channels),
            'channels' => $channels,
        ]);
        break;

    case 'matches':
        $source = trim((string) ($_GET['source'] ?? DEFAULT_MATCH_SOURCE));
        if ($source === '') {
            $source = DEFAULT_MATCH_SOURCE;
        }
        $resp = httpFetch($source, 15, 3145728);
        if (!$resp['ok']) {
            jsonResponse([
                'ok' => false,
                'source' => $source,
                'error' => $resp['error'] ?: 'تعذر جلب المباريات من المصدر',
                'matches' => [],
            ], $resp['code'] >= 400 ? $resp['code'] : 502);
        }
        $matches = parseYallaShootMatches($resp['body']);
        jsonResponse([
            'ok' => true,
            'source' => $source,
            'count' => count($matches),
            'matches' => $matches,
        ]);
        break;

    case 'proxy':
        $target = trim((string) ($_GET['url'] ?? ''));
        if ($target === '' || !isPublicSafeUrl($target)) {
            jsonResponse(['ok' => false, 'error' => 'رابط البث غير صالح أو غير مسموح به'], 400);
        }
        $resp = httpFetch($target, 15, 10485760);
        if (!$resp['ok']) {
            jsonResponse(['ok' => false, 'error' => $resp['error'] ?: 'تعذر جلب البث'], 502);
        }

        $isM3u8 = str_contains(strtolower($target), '.m3u8')
            || str_contains(strtolower($resp['contentType']), 'mpegurl')
            || str_starts_with(ltrim($resp['body']), '#EXTM3U');

        if ($isM3u8) {
            $selfScheme = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') ? 'https' : 'http';
            $selfHost = $_SERVER['HTTP_HOST'] ?? '';
            $selfPath = strtok((string) ($_SERVER['REQUEST_URI'] ?? '/api.php'), '?');
            $proxyBase = ($selfHost !== '' ? "$selfScheme://$selfHost$selfPath" : 'api.php') . '?action=proxy&url=';

            $rewritten = [];
            foreach (preg_split('/\r?\n/', $resp['body']) ?: [] as $line) {
                $trimmed = trim($line);
                if ($trimmed === '') {
                    $rewritten[] = $line;
                    continue;
                }
                if ($trimmed[0] === '#') {
                    // Rewrite URI="..." inside #EXT-X-KEY or #EXT-X-MEDIA tags
                    $rewritten[] = preg_replace_callback('/URI="([^"]+)"/i', static function ($m) use ($target, $proxyBase) {
                        $abs = resolveUrl($target, $m[1]);
                        return 'URI="' . $proxyBase . rawurlencode($abs) . '"';
                    }, $line);
                } else {
                    $abs = resolveUrl($target, $trimmed);
                    $rewritten[] = $proxyBase . rawurlencode($abs);
                }
            }
            header('Content-Type: application/vnd.apple.mpegurl; charset=utf-8');
            echo implode("\n", $rewritten);
            exit;
        }

        header('Content-Type: ' . ($resp['contentType'] !== '' ? $resp['contentType'] : 'video/mp2t'));
        echo $resp['body'];
        exit;

    default:
        jsonResponse(['ok' => false, 'error' => 'Unknown action'], 400);
}
