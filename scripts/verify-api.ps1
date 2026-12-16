$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080'
$script:failures = 0
$script:passes = 0

function Call($method, $path, $body = $null) {
    $params = @{ Method = $method; Uri = "$base$path"; SkipHttpErrorCheck = $true; ContentType = 'application/json' }
    if ($null -ne $body) { $params.Body = ($body | ConvertTo-Json -Depth 6 -Compress) }
    $r = Invoke-WebRequest @params
    $json = $null
    if ($r.Content) { try { $json = $r.Content | ConvertFrom-Json } catch {} }
    $location = $null
    try { $location = @($r.Headers['Location'])[0] } catch {}
    [pscustomobject]@{ Status = [int]$r.StatusCode; Body = $json; Raw = $r.Content; Location = $location }
}
function Check($name, $cond, $detail = '') {
    if ($cond) { $script:passes++; Write-Host "PASS  $name" }
    else { $script:failures++; Write-Host "FAIL  $name  $detail" -ForegroundColor Red }
}
function Names($arr) { @($arr | ForEach-Object { $_.name }) }

Write-Host "=== 0. Skills ==="
$r = Call GET '/api/v1/skills'
Check 'GET /skills -> 200' ($r.Status -eq 200) $r.Raw
$skills = $r.Body
Check 'GET /skills -> 10 seeded skills' (@($skills).Count -eq 10) "count=$(@($skills).Count)"
foreach ($s in $skills) { Write-Host ("      skill {0} = {1} ({2})" -f $s.id, $s.name, $s.category) }
$skillId = @{}; foreach ($s in $skills) { $skillId[$s.name] = $s.id }
$r = Call GET "/api/v1/skills/$($skillId['Java'])"
Check 'GET /skills/{id} -> 200' ($r.Status -eq 200) $r.Raw

Write-Host "`n=== 1. Developer ==="
$aarav = @{
    name = 'Aarav Sharma'; email = 'aarav.sharma@example.com'; phoneNumber = '+919876543210'
    bio = 'Backend developer focused on Spring Boot and PostgreSQL.'
    githubUrl = 'https://github.com/aarav-sharma'; linkedInUrl = 'https://www.linkedin.com/in/aarav-sharma'
    yearsOfExperience = 3.5; skillIds = @($skillId['Java'], $skillId['PostgreSQL'], $skillId['Spring Boot'])
}
$r = Call POST '/api/v1/developers' $aarav
Check 'POST /developers -> 201' ($r.Status -eq 201) $r.Raw
$dev1 = $r.Body.id
Check 'POST /developers -> Location header points at new resource' ($r.Location -eq "/api/v1/developers/$dev1") "Location=$($r.Location)"
Check 'POST /developers -> id/createdAt/updatedAt returned' ($dev1 -and $r.Body.createdAt -and $r.Body.updatedAt) $r.Raw
Check 'POST /developers -> 3 skill summaries, no recursive fields' (@($r.Body.skills).Count -eq 3 -and $null -eq $r.Body.skills[0].developers) $r.Raw
Check 'POST /developers -> activeProjectCount = 0' ($r.Body.activeProjectCount -eq 0) $r.Raw
Write-Host "      developerId = $dev1"

$dupEmail = @{ name = 'Duplicate Email'; email = 'aarav.sharma@example.com'; phoneNumber = '+919999999999'; bio = 'x'; yearsOfExperience = 1.0; skillIds = @() }
$r = Call POST '/api/v1/developers' $dupEmail
Check 'POST /developers duplicate email -> 409' ($r.Status -eq 409) $r.Raw
Write-Host "      409 body: $($r.Raw)"

$dupPhone = @{ name = 'Duplicate Phone'; email = 'dup.phone@example.com'; phoneNumber = '+919876543210'; bio = 'x'; yearsOfExperience = 1.0; skillIds = @() }
$r = Call POST '/api/v1/developers' $dupPhone
Check 'POST /developers duplicate phone -> 409' ($r.Status -eq 409) $r.Raw

$meera = @{
    name = 'Meera Iyer'; email = 'meera.iyer@example.com'; phoneNumber = '+919812345678'
    bio = 'Frontend engineer exploring full-stack work.'; yearsOfExperience = 2.0
    skillIds = @($skillId['Python'], $skillId['React'])
}
$r = Call POST '/api/v1/developers' $meera
Check 'POST /developers (second) -> 201' ($r.Status -eq 201) $r.Raw
$dev2 = $r.Body.id

$r = Call GET '/api/v1/developers'
Check 'GET /developers -> 200' ($r.Status -eq 200 -and @($r.Body).Count -eq 2) $r.Raw
Check 'GET /developers -> no entity fields (projectsOwned/projectsEnrolled)' ($null -eq $r.Body[0].projectsOwned -and $null -eq $r.Body[0].projectsEnrolled) $r.Raw

$r = Call GET "/api/v1/developers/$dev1"
Check 'GET /developers/{id} -> 200' ($r.Status -eq 200 -and $r.Body.email -eq 'aarav.sharma@example.com') $r.Raw
$r = Call GET '/api/v1/developers/999999'
Check 'GET /developers/999999 -> 404' ($r.Status -eq 404 -and $r.Body.status -eq 404) $r.Raw
Write-Host "      404 body: $($r.Raw)"

$r = Call GET '/api/v1/developers/abc'
Check 'GET /developers/abc -> 400 (type mismatch, not 500)' ($r.Status -eq 400) "got $($r.Status): $($r.Raw)"

# PUT: full replacement
$putBody = @{
    name = 'Aarav Sharma'; email = 'aarav.sharma@example.com'; phoneNumber = '+919876543210'
    bio = 'Backend developer. Now also writing Dockerfiles.'
    githubUrl = 'https://github.com/aarav-sharma'; linkedInUrl = 'https://www.linkedin.com/in/aarav-sharma'
    yearsOfExperience = 4.0; skillIds = @($skillId['Java'], $skillId['Docker'])
}
$beforePut = (Call GET "/api/v1/developers/$dev1").Body
$r = Call PUT "/api/v1/developers/$dev1" $putBody
Check 'PUT /developers/{id} -> 200' ($r.Status -eq 200) $r.Raw
Check 'PUT -> skills replaced [Docker, Java]' ((Names $r.Body.skills) -join ',' -eq 'Docker,Java') ((Names $r.Body.skills) -join ',')
Check 'PUT -> yearsOfExperience 4.0' ($r.Body.yearsOfExperience -eq 4.0) $r.Raw
Check 'PUT -> createdAt preserved, updatedAt advanced' ($r.Body.createdAt -eq $beforePut.createdAt -and $r.Body.updatedAt -gt $beforePut.updatedAt) "before=$($beforePut.updatedAt) after=$($r.Body.updatedAt)"

$conflictPut = @{
    name = 'Aarav Sharma'; email = 'meera.iyer@example.com'; phoneNumber = '+919876543210'
    bio = 'Conflict.'; yearsOfExperience = 4.0; skillIds = @($skillId['Java'])
}
$r = Call PUT "/api/v1/developers/$dev1" $conflictPut
Check 'PUT /developers/{id} taken email -> 409' ($r.Status -eq 409) "got $($r.Status): $($r.Raw)"

# PATCH: partial
$beforePatch = (Call GET "/api/v1/developers/$dev1").Body
$r = Call PATCH "/api/v1/developers/$dev1" @{ bio = 'Backend developer who also automates deployments.'; yearsOfExperience = 4.5 }
Check 'PATCH /developers/{id} -> 200' ($r.Status -eq 200) $r.Raw
Check 'PATCH -> changed fields applied' ($r.Body.yearsOfExperience -eq 4.5 -and $r.Body.bio -like '*automates deployments*') $r.Raw
Check 'PATCH -> name/email/phone/urls/skills untouched' (
    $r.Body.name -eq 'Aarav Sharma' -and $r.Body.email -eq 'aarav.sharma@example.com' -and
    $r.Body.phoneNumber -eq '+919876543210' -and $r.Body.githubUrl -eq 'https://github.com/aarav-sharma' -and
    $r.Body.linkedInUrl -eq 'https://www.linkedin.com/in/aarav-sharma' -and
    ((Names $r.Body.skills) -join ',') -eq 'Docker,Java') $r.Raw
Check 'PATCH -> createdAt preserved' ($r.Body.createdAt -eq $beforePatch.createdAt) $r.Raw

$r = Call PATCH "/api/v1/developers/$dev1" @{ skillIds = @($skillId['Java'], $skillId['PostgreSQL'], $skillId['Spring Boot']) }
Check 'PATCH {skillIds} -> skills replaced, no duplicates' ((Names $r.Body.skills) -join ',' -eq 'Java,PostgreSQL,Spring Boot') ((Names $r.Body.skills) -join ',')
Check 'PATCH {skillIds} -> other fields untouched (yearsOfExperience 4.5)' ($r.Body.yearsOfExperience -eq 4.5) $r.Raw

# PATCH: explicit null for a required field is rejected, and the rest of the
# same request must not be applied (atomic rejection).
$beforeNull = (Call GET "/api/v1/developers/$dev1").Body
$r = Call PATCH "/api/v1/developers/$dev1" @{ bio = 'should not be applied'; name = $null }
Check 'PATCH explicit null required field -> 400' ($r.Status -eq 400) $r.Raw
$r2 = Call GET "/api/v1/developers/$dev1"
Check 'PATCH rejected atomically -> name and bio unchanged' ($r2.Body.name -eq $beforeNull.name -and $r2.Body.bio -eq $beforeNull.bio) $r2.Raw

# PATCH: explicit null clears the optional nullable fields.
$r = Call PATCH "/api/v1/developers/$dev1" @{ githubUrl = $null; linkedInUrl = $null; yearsOfExperience = $null }
Check 'PATCH explicit null optional fields -> 200, cleared' (
    $r.Status -eq 200 -and $null -eq $r.Body.githubUrl -and
    $null -eq $r.Body.linkedInUrl -and $null -eq $r.Body.yearsOfExperience) $r.Raw
$r = Call PATCH "/api/v1/developers/$dev1" @{
    githubUrl = 'https://github.com/aarav-sharma'
    linkedInUrl = 'https://www.linkedin.com/in/aarav-sharma'
    yearsOfExperience = 4.5
}
Check 'PATCH restore optional fields -> 200' ($r.Status -eq 200 -and $r.Body.yearsOfExperience -eq 4.5) $r.Raw

$r = Call PATCH "/api/v1/developers/$dev1" @{ skillIds = $null }
Check 'PATCH explicit null skillIds -> 400 (use [] to clear)' ($r.Status -eq 400) $r.Raw

$r = Call PATCH "/api/v1/developers/$dev1" @{ nickname = 'Aarav' }
Check 'PATCH unknown field -> 400 (rejected, not ignored)' ($r.Status -eq 400) $r.Raw

$r = Call PATCH "/api/v1/developers/$dev2" @{ email = 'aarav.sharma@example.com' }
Check 'PATCH /developers/{id} taken email -> 409' ($r.Status -eq 409) $r.Raw
$r = Call PATCH '/api/v1/developers/999999' @{ bio = 'Nobody.' }
Check 'PATCH /developers/999999 -> 404' ($r.Status -eq 404) $r.Raw

# PATCH validation
$r = Call POST '/api/v1/developers' @{ name = 'A'; email = 'not-an-email'; phoneNumber = '123'; bio = ''; yearsOfExperience = -5 }
Check 'POST /developers invalid body -> 400' ($r.Status -eq 400) $r.Raw
Write-Host "      400 body: $($r.Raw)"

# Search
$r = Call GET '/api/v1/developers/search?skill=java'
Check 'GET /developers/search?skill=java -> 200, only Aarav' ($r.Status -eq 200 -and @($r.Body).Count -eq 1 -and $r.Body[0].name -eq 'Aarav Sharma') $r.Raw
$r = Call GET '/api/v1/developers/search?skill=Rust'
Check 'GET /developers/search?skill=Rust -> 200 []' ($r.Status -eq 200 -and @($r.Body).Count -eq 0) $r.Raw

Write-Host "`n=== 2. Project ==="
$p1 = @{ projectTitle = 'DevConnect API'; description = 'Developer collaboration platform backend.'; githubUrl = 'https://github.com/aarav-sharma/devconnect-api'; ownerId = $dev1; skillIds = @($skillId['Java'], $skillId['PostgreSQL'], $skillId['Spring Boot']) }
$r = Call POST '/api/v1/projects' $p1
Check 'POST /projects -> 201' ($r.Status -eq 201) $r.Raw
$proj1 = $r.Body.projectId
Check 'POST /projects -> Location header points at new resource' ($r.Location -eq "/api/v1/projects/$proj1") "Location=$($r.Location)"
Check 'POST /projects -> owner summary only (id, name)' ($r.Body.owner.id -eq $dev1 -and $r.Body.owner.name -eq 'Aarav Sharma' -and $null -eq $r.Body.owner.email) $r.Raw
Check 'POST /projects -> 3 techStack entries, memberCount 0, createdAt set' (@($r.Body.techStack).Count -eq 3 -and $r.Body.memberCount -eq 0 -and $r.Body.createdAt) $r.Raw
Check 'POST /projects -> empty members array (no entity graph)' (@($r.Body.members).Count -eq 0) $r.Raw
Write-Host "      projectId = $proj1"

$p2 = @{ projectTitle = 'DevConnect CLI'; description = 'Command line client for DevConnect.'; ownerId = $dev1; skillIds = @($skillId['Python']) }
$r = Call POST '/api/v1/projects' $p2
Check 'POST /projects (second) -> 201' ($r.Status -eq 201) $r.Raw
$proj2 = $r.Body.projectId

$r = Call POST '/api/v1/projects' @{ projectTitle = 'Orphan'; description = 'x'; ownerId = 999999; skillIds = @($skillId['Java']) }
Check 'POST /projects unknown owner -> 404' ($r.Status -eq 404) $r.Raw
Write-Host "      404 body: $($r.Raw)"
$r = Call POST '/api/v1/projects' @{ projectTitle = 'Bad Skill'; description = 'x'; ownerId = $dev1; skillIds = @($skillId['Java'], 999999) }
Check 'POST /projects unknown skill -> 404' ($r.Status -eq 404) $r.Raw
$r = Call POST '/api/v1/projects' @{ projectTitle = ''; description = ''; ownerId = $null }
Check 'POST /projects invalid body -> 400' ($r.Status -eq 400) $r.Raw
$r = Call POST '/api/v1/projects' @{ projectTitle = 'Null members'; description = 'x'; ownerId = $dev1; members = $null }
Check 'POST /projects members:null -> 400 (use [])' ($r.Status -eq 400) $r.Raw
$r = Call POST '/api/v1/projects' @{ projectTitle = 'Typo'; description = 'x'; ownerId = $dev1; deadline = 'tomorrow' }
Check 'POST /projects unknown field -> 400' ($r.Status -eq 400) $r.Raw

$r = Call GET '/api/v1/projects'
Check 'GET /projects -> 200, 2 projects' ($r.Status -eq 200 -and @($r.Body).Count -eq 2) $r.Raw
$r = Call GET "/api/v1/projects/$proj1"
Check 'GET /projects/{id} -> 200' ($r.Status -eq 200 -and $r.Body.projectTitle -eq 'DevConnect API') $r.Raw
$r = Call GET '/api/v1/projects/999999'
Check 'GET /projects/999999 -> 404' ($r.Status -eq 404) $r.Raw

$beforePatch = (Call GET "/api/v1/projects/$proj1").Body
$putP = @{ projectTitle = 'DevConnect API v1'; description = 'Backend, now containerised.'; githubUrl = 'https://github.com/aarav-sharma/devconnect-api'; ownerId = $dev1; skillIds = @($skillId['Java'], $skillId['Docker']) }
$r = Call PUT "/api/v1/projects/$proj1" $putP
Check 'PUT /projects/{id} -> 200' ($r.Status -eq 200) $r.Raw
Check 'PUT -> title + techStack replaced [Docker, Java]' ($r.Body.projectTitle -eq 'DevConnect API v1' -and ((Names $r.Body.techStack) -join ',') -eq 'Docker,Java') $r.Raw
Check 'PUT -> createdAt preserved' ($r.Body.createdAt -eq $beforePatch.createdAt) $r.Raw

$r = Call PATCH "/api/v1/projects/$proj1" @{ description = 'Backend for DevConnect, with Docker support.' }
Check 'PATCH /projects/{id} -> 200' ($r.Status -eq 200) $r.Raw
Check 'PATCH -> description changed, other fields untouched' (
    $r.Body.description -eq 'Backend for DevConnect, with Docker support.' -and $r.Body.projectTitle -eq 'DevConnect API v1' -and
    $r.Body.githubUrl -eq 'https://github.com/aarav-sharma/devconnect-api' -and
    ((Names $r.Body.techStack) -join ',') -eq 'Docker,Java' -and $r.Body.owner.id -eq $dev1) $r.Raw

$r = Call PATCH "/api/v1/projects/$proj1" @{ ownerId = $dev2 }
Check 'PATCH {ownerId} -> owner changed to Meera' ($r.Status -eq 200 -and $r.Body.owner.id -eq $dev2 -and $r.Body.owner.name -eq 'Meera Iyer') $r.Raw
$r = Call PATCH "/api/v1/projects/$proj1" @{ ownerId = $dev1 }
Check 'PATCH {ownerId} restore -> 200' ($r.Status -eq 200 -and $r.Body.owner.id -eq $dev1) $r.Raw
$r = Call PATCH "/api/v1/projects/$proj1" @{ ownerId = 999999 }
Check 'PATCH unknown ownerId -> 404' ($r.Status -eq 404) $r.Raw
$r = Call PATCH '/api/v1/projects/999999' @{ projectTitle = 'Nobody' }
Check 'PATCH /projects/999999 -> 404' ($r.Status -eq 404) $r.Raw

$r = Call GET '/api/v1/projects/search?skill=Java'
Check 'GET /projects/search?skill=Java -> 200, only DevConnect API v1' ($r.Status -eq 200 -and @($r.Body).Count -eq 1 -and $r.Body[0].projectTitle -eq 'DevConnect API v1') $r.Raw
$r = Call GET '/api/v1/projects/search?skill=spring%20boot'
Check 'GET /projects/search?skill=spring%20boot -> 200 []' ($r.Status -eq 200 -and @($r.Body).Count -eq 0) $r.Raw
$r = Call GET '/api/v1/projects/search?skill=Rust'
Check 'GET /projects/search?skill=Rust -> 200 []' ($r.Status -eq 200 -and @($r.Body).Count -eq 0) $r.Raw

$r = Call GET "/api/v1/projects/developers/$dev1"
$ids = @($r.Body | ForEach-Object { $_.projectId })
Check 'GET /projects/developers/{id} -> 200, both projects, no duplicates' ($r.Status -eq 200 -and $ids.Count -eq 2 -and ($ids | Select-Object -Unique).Count -eq 2 -and ($ids -contains $proj1) -and ($ids -contains $proj2)) "ids=$($ids -join ',')"
$r = Call GET "/api/v1/projects/developers/$dev2"
Check 'GET /projects/developers/{id2} -> 200 []' ($r.Status -eq 200 -and @($r.Body).Count -eq 0) $r.Raw
$r = Call GET '/api/v1/projects/developers/999999'
Check 'GET /projects/developers/999999 -> 404' ($r.Status -eq 404) $r.Raw

# Membership management: members: [{ developerId, role }] replaces the list.
$r = Call PATCH "/api/v1/projects/$proj2" @{ members = @(
    @{ developerId = $dev2; role = 'CONTRIBUTOR' },
    @{ developerId = $dev1; role = 'MENTOR' }
) }
Check 'PATCH {members} -> 200, two memberships returned' ($r.Status -eq 200 -and @($r.Body.members).Count -eq 2 -and $r.Body.memberCount -eq 2) $r.Raw
$meeraMember = @($r.Body.members | Where-Object { $_.developerId -eq $dev2 })[0]
Check 'PATCH {members} -> member summary (id/name/role/joinedAt)' (
    $meeraMember.name -eq 'Meera Iyer' -and $meeraMember.role -eq 'CONTRIBUTOR' -and $meeraMember.joinedAt) $r.Raw
$meeraJoinedAt = $meeraMember.joinedAt

$r = Call PATCH "/api/v1/projects/$proj2" @{ members = @(
    @{ developerId = $dev2; role = 'ADMIN' },
    @{ developerId = $dev1; role = 'MENTOR' }
) }
$meeraMember = @($r.Body.members | Where-Object { $_.developerId -eq $dev2 })[0]
Check 'PATCH role change -> keeps original joinedAt' ($r.Status -eq 200 -and $meeraMember.role -eq 'ADMIN' -and $meeraMember.joinedAt -eq $meeraJoinedAt) "before=$meeraJoinedAt after=$($meeraMember.joinedAt)"

$r = Call PATCH "/api/v1/projects/$proj2" @{ members = @(
    @{ developerId = $dev2; role = 'ADMIN' },
    @{ developerId = $dev2; role = 'MENTOR' }
) }
Check 'PATCH duplicate member -> 409' ($r.Status -eq 409) $r.Raw
$r = Call PATCH "/api/v1/projects/$proj2" @{ members = @(@{ developerId = 999999; role = 'ADMIN' }) }
Check 'PATCH unknown member developerId -> 404' ($r.Status -eq 404) $r.Raw
$r = Call PATCH "/api/v1/projects/$proj2" @{ members = $null }
Check 'PATCH members:null -> 400 (use [])' ($r.Status -eq 400) $r.Raw

# The owner is also a member of proj2, but the developer-projects query must
# still return each project once (DISTINCT).
$r = Call GET "/api/v1/projects/developers/$dev1"
$ids = @($r.Body | ForEach-Object { $_.projectId })
Check 'Owner also member -> no duplicate projects' ($r.Status -eq 200 -and $ids.Count -eq 2 -and ($ids | Select-Object -Unique).Count -eq 2) "ids=$($ids -join ',')"

$r = Call PATCH "/api/v1/projects/$proj2" @{ members = @() }
Check 'PATCH members:[] -> memberships cleared' ($r.Status -eq 200 -and @($r.Body.members).Count -eq 0 -and $r.Body.memberCount -eq 0) $r.Raw

$r = Call GET "/api/v1/developers/$dev1"
Check 'Developer activeProjectCount = 2 after creating 2 projects' ($r.Body.activeProjectCount -eq 2) $r.Raw

# PUT clears omitted nullable fields / skills (full replacement contract)
$r = Call PUT "/api/v1/developers/$dev2" @{ name = 'Meera Iyer'; email = 'meera.iyer@example.com'; phoneNumber = '+919812345678'; bio = 'Updated via PUT without skills or URLs.'; yearsOfExperience = 2.0 }
Check 'PUT omitting nullable fields/skills -> 200, cleared' ($r.Status -eq 200 -and $null -eq $r.Body.githubUrl -and $null -eq $r.Body.linkedInUrl -and @($r.Body.skills).Count -eq 0) $r.Raw

# restore Meera's skills so the DB state is tidy
$r = Call PUT "/api/v1/developers/$dev2" ($meera)
Check 'PUT restore Meera -> 200' ($r.Status -eq 200 -and @($r.Body.skills).Count -eq 2) $r.Raw

Write-Host "`n=== Health ==="
$r = Call GET '/health'
Check 'GET /health -> 200' ($r.Status -eq 200) $r.Raw

Write-Host "`n===== SUMMARY: $script:passes passed, $script:failures failed ====="
if ($script:failures -gt 0) { exit 1 }
