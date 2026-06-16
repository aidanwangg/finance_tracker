# REST Features in This App — Talking Points

A cheat sheet for explaining the REST design of the finance tracker.
Each card: **what it is** (plain English) → **proof in our app** → **say this** (soundbite).

Base URL: `http://localhost:8080`

---

## 1. Resources, not actions

**What it is:** The API is organized around *things* (nouns), not commands. The verb lives in the HTTP method, never the URL.

**Proof:** `/transactions` (the collection), `/transactions/{id}` (one item), `/summary` (a computed view). No `/getTransaction` or `/deleteTransaction`.

**Say this:** "Every URL names a resource. What you *do* to it is the HTTP method — that's the uniform interface."

---

## 2. HTTP methods map to CRUD

**What it is:** Each operation uses the method that already means that thing in HTTP.

| Method | URL | Does | Returns |
|--------|-----|------|---------|
| POST | `/transactions` | Create | 201 |
| GET | `/transactions` | List all | 200 |
| GET | `/transactions/{id}` | Read one | 200 |
| PUT | `/transactions/{id}` | Replace | 200 |
| DELETE | `/transactions/{id}` | Delete | 204 |

**Say this:** "We didn't invent verbs — POST/GET/PUT/DELETE already mean create/read/update/delete."

---

## 3. Safe & idempotent methods

**What it is:**
- **Safe** = read-only, changes nothing (`GET`).
- **Idempotent** = doing it twice ends in the same state (`GET`, `PUT`, `DELETE`).
- `POST` is neither — call it twice, get two rows.

**Proof:** `PUT /transactions/1` twice → same final record. `POST /transactions` twice → two records.

**Say this:** "GET never changes data; PUT and DELETE are repeat-safe; POST is the one that creates something new each time."

---

## 4. Meaningful status codes

**What it is:** We use HTTP's own status numbers instead of always returning 200 with an error flag inside.

**Proof:**
- `201 Created` — POST succeeded
- `200 OK` — read/update succeeded
- `204 No Content` — DELETE succeeded, nothing to send back
- `404 Not Found` — resource doesn't exist
- `400 Bad Request` — client sent bad input

**Say this:** "The status code tells you what happened before you even read the body."

---

## 5. Location header on create

**What it is:** When we create something, we tell the client where it now lives.

**Proof:**
```
POST /transactions  ->  201 Created
Location: http://localhost:8080/transactions/1
```
You can immediately `GET` that URL.

**Say this:** "201 plus a Location header is the proper 'created, and here's its address' handshake."

---

## 6. Filtering with query parameters

**What it is:** Narrowing a collection goes in the query string, not a new path.

**Proof:** `GET /transactions?category=FOOD` returns only food transactions. Same resource, filtered view.

**Say this:** "A filter isn't a new resource, so it's a query param — not a new URL."

---

## 7. JSON representations + content negotiation

**What it is:** The client and server exchange a *representation* (JSON) of the resource, separate from how it's stored.

**Proof:** Requests send `Content-Type: application/json`; responses set it too. Inbound JSON maps to a request DTO, not directly to the database entity.

**Say this:** "The JSON on the wire is a representation — the stored record and the API shape can change independently."

---

## 8. Input validation as a contract

**What it is:** The server enforces its own rules rather than trusting the client.

**Proof:** `POST` with a blank description → `400` with message `description: description must not be blank`.

**Say this:** "Bad input gets a 400 with a clear reason — the API defends its own contract."

---

## 9. Consistent error shape

**What it is:** Every error — 404, 400, bad value, malformed JSON — comes back in the same JSON envelope.

**Proof:**
```json
{
  "timestamp": "2026-06-15T15:40:46Z",
  "status": 404,
  "error": "Not Found",
  "message": "Transaction not found: 999"
}
```

**Say this:** "Errors are as predictable as successes — one shape everywhere, handled centrally."

---

## 10. Stateless

**What it is:** Every request carries everything the server needs. No session, no server-side memory of past calls.

**Proof:** No login/session anywhere; each curl call stands alone.

**Say this:** "Any request can hit any server instance — that's what lets a REST service scale out."

---

## 11. Derived resource

**What it is:** A computed, read-only resource can have its own URL.

**Proof:** `GET /summary` → `{"totalIncome":..., "totalExpenses":..., "netBalance":...}`. Read-only, so GET only.

**Say this:** "The summary isn't stored — it's computed — but it's still a resource you can GET."

---

## 12. Update in place (PUT) — and it's wired into the UI

**What it is:** Changing an existing record by sending its full new version to that record's own URL. The resource keeps its identity (same `id`, same URL) — this is a true update, not a delete-and-readd.

**Proof:** `PUT /transactions/1` with a new body returns `200` and the record still has `id: 1`. In the web page, each row's **Edit** button loads the values into the form, the button changes to **Save**, and saving sends the `PUT`. The *same* form does `POST` when adding and `PUT` when editing — the UI picks the method based on what you're doing.

**Say this:** "Editing reuses the resource's URL with PUT, so it keeps its identity — that's why it's an update, not deleting and re-adding a brand-new row."

---

## The one we *don't* do: HATEOAS (Level 3)

**What it is:** Responses would embed hypermedia links (`_links`) so a client discovers what it can do next.

**Status:** Not implemented — our only taste of it is the `Location` header on create. Most production JSON APIs deliberately stop where we are.

**Say this:** "We're a solid Richardson **Level 2** API — resources, proper verbs, real status codes. Level 3 adds hypermedia links, which most JSON APIs skip on purpose."

---

## 30-second summary

> "It's a Level 2 REST API. Resources are nouns (`/transactions`), the HTTP method is the verb (GET/POST/PUT/DELETE), and we lean on HTTP's status codes (201/200/204/404/400). Creates return a Location header, filters use query params, everything speaks JSON, errors share one consistent shape, and it's fully stateless. The web page is a client of this API — adding uses POST and editing a row uses PUT against that row's URL."
