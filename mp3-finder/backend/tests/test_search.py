from app.main import audio_format, build_dork, build_dork_queries, relevance_score


def test_dork_contains_directory_pattern_and_user_query():
    query = build_dork("2Pac Changes")
    assert 'intitle:"index of"' in query
    assert '("/music" OR "/mp3" OR "/audio")' in query
    assert '"2Pac Changes"' in query


def test_dork_strips_quotes_and_normalizes_whitespace():
    assert '"AC DC Back In Black"' in build_dork('  AC   DC "Back In Black"  ')


def test_search_query_variants_are_unique_and_include_phrase():
    variants = build_dork_queries("2Pac Changes")
    assert len(variants) == 2
    assert '"2Pac Changes"' in variants[0]
    assert all('intitle:"index of"' in item for item in variants)


def test_relevance_ranks_matching_track_filename_higher():
    exact = relevance_score("2Pac Changes", "2Pac - Changes.mp3", "https://host/music/2Pac-Changes.mp3")
    partial = relevance_score("2Pac Changes", "2Pac - Brenda's Got a Baby.mp3", "https://host/music/other.mp3")
    assert exact > partial


def test_audio_format_supports_common_formats():
    assert audio_format("https://example.org/music/song.mp3") == "mp3"
    assert audio_format("https://example.org/music/song.flac?download=1") == "flac"
    assert audio_format("https://example.org/music/song.m4a") == "m4a"
