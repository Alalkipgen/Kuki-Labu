"""The release rule's two constants, shared by every data tool (docs/DATA.md).

SETTLED: the rightsStatus values a release may carry. "permission" (a
written grant), "public-domain" (RIGHTS.md evidence) and "owner-decision"
(the owner digitised the book himself and publishes it with credit to its
publisher; recorded in docs/DECISIONS.md). Everything else is unsettled
and left out of releases.

RELEASE_PROOFREAD: the lowest proofread pass a song of a settled book may
have in a release.
"""

SETTLED = frozenset({"permission", "public-domain", "owner-decision"})
RELEASE_PROOFREAD = 1
