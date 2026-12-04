from app.main import audio_format, build_dork


def test_dork_contains_directory_pattern_and_user_query():
    query = build_dork("2Pac Changes")
    assert 'intitle:"index of"' in query
    assert '("/music" OR "/mp3" OR "/audio")' in query
    assert '"2Pac Changes"' in query


def test_dork_strips_quotes_and_normalizes_whitespace():
    assert '"AC DC Back In Black"' in build_dork('  AC   DC "Back In Black"  ')


def test_audio_format_supports_common_formats():
    assert audio_format("https://example.org/music/song.mp3") == "mp3"
    assert audio_format("https://example.org/music/song.flac?download=1") == "flac"
    assert audio_format("https://example.org/music/song.m4a") == "m4a"
