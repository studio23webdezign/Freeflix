-- Seed only research candidates. No permissions are approved and no source is enabled.
insert into private.sources (
  slug,name,provider_country,homepage_url,terms_url,review_status,
  discovery_allowed,metadata_allowed,artwork_allowed,embed_allowed,
  direct_playback_allowed,provider_sdk_allowed,commercial_use_allowed,
  enabled,last_reviewed_at
) values
 (
  'internet-archive','Internet Archive','US','https://archive.org',
  'https://archive.org/about/terms.php','research_required',
  false,false,false,false,false,false,false,false,null
 ),
 (
  'wikimedia-commons','Wikimedia Commons',null,'https://commons.wikimedia.org',
  'https://commons.wikimedia.org/wiki/Commons:Reusing_content_outside_Wikimedia','research_required',
  false,false,false,false,false,false,false,false,null
 )
on conflict (slug) do nothing;

insert into private.source_terms_reviews (
  source_id,terms_url,reviewer,discovery_allowed,metadata_allowed,
  artwork_allowed,embed_allowed,direct_playback_allowed,commercial_use_allowed,notes,evidence_url
)
select s.id, s.terms_url, 'FREEFLIX initial qualification', false,false,false,false,false,false,
  case s.slug
    when 'internet-archive' then 'Candidate only. Rights and reuse terms vary by item; Internet Archive states that use is at the user''s risk and many works are non-commercial/attribution-only. Item-level rights evidence and playback permissions are mandatory.'
    when 'wikimedia-commons' then 'Candidate only. Reuse conditions vary per file; each file page and licence must be checked. Commons media is not assumed to be feature-length entertainment or a licensed playback catalogue.'
  end,
  s.terms_url
from private.sources s
where s.slug in ('internet-archive','wikimedia-commons')
  and not exists (select 1 from private.source_terms_reviews r where r.source_id=s.id);
