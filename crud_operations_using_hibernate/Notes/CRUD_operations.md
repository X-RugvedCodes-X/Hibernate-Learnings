
***

# 1) Best-practice code to update `Student` in Hibernate 7.2.x

This is the **recommended update flow** when you want to update an existing row by id.

## ✅ Best-practice update code

```java
package com.dada.app;

import org.hibernate.Session;
import org.hibernate.Transaction;
import com.dada.model.Student;

public class Main {
  public static void main(String[] args) {
    // Close SessionFactory once when JVM exits
    Runtime.getRuntime().addShutdownHook(new Thread(HibernateUtil::shutdown));

    Transaction tx = null;

    try (Session session = HibernateUtil.getSessionFactory().openSession()) {
      tx = session.beginTransaction();

      // 1) Load the entity you want to update
      Student student = session.find(Student.class, 2);

      // 2) Handle "not found" safely
      if (student == null) {
        System.out.println("Student not found");
        tx.rollback();
        return;
      }

      // 3) Update only if needed
      boolean changed = false;

      if (!"Rugved Raorane".equals(student.getName())) {
        student.setName("Rugved Raorane");
        changed = true;
      }

      if (!"Nagpur".equals(student.getCity())) {
        student.setCity("Nagpur");
        changed = true;
      }

      // 4) Commit only once; Hibernate dirty-checks managed entities
      if (changed) {
        tx.commit();
        System.out.println("Student updated successfully");
      } else {
        tx.rollback(); // no real change; optional, but clean
        System.out.println("No changes needed");
      }

    } catch (Exception e) {
      if (tx != null && tx.isActive()) {
        tx.rollback();
      }
      e.printStackTrace();
    }
  }
}
```

***

# 2) Why this is the best-practice update pattern

This pattern works because `session.find()` returns a **managed / persistent entity** inside the current session. Once the object is managed, Hibernate tracks changes in the persistence context (its first-level cache) and will automatically generate `UPDATE` SQL during flush/commit if any fields changed. Hibernate’s persistence context is the **first-level cache**, enabled by default and scoped to the `Session`; the second-level cache, by contrast, is optional and scoped to the `SessionFactory`. [\[docs.hibernate.org\]](https://docs.hibernate.org/stable/orm/userguide/html_single/), [\[baeldung.com\]](https://www.baeldung.com/hibernate-second-level-cache), [\[github.com\]](https://github.com/hibernate/hibernate-orm/blob/main/documentation/src/main/asciidoc/userguide/chapters/caching/Caching.adoc)

So this line:

```java
Student student = session.find(Student.class, 2);
```

makes `student` a **persistent object**.

And these lines:

```java
student.setName("Rugved Raorane");
student.setCity("Nagpur");
```

do **not** require `session.update()` or `session.merge()` in the same session. Hibernate sees the object changed and updates it on commit.

***

# 3) The most important mental model: entity states

This is the foundation of Hibernate.

## A) Transient

A new object not known to Hibernate yet.

```java
Student s = new Student();
s.setName("Rugved");
```

This object is just a normal Java object.

***

## B) Persistent / Managed

An object attached to the current `Session`.

```java
Student s = session.find(Student.class, 2);
```

Now Hibernate tracks it.

✅ Dirty checking works  
✅ Level 1 cache applies  
✅ Changes auto-update on commit

***

## C) Detached

An object that **was** managed in an old session, but that session is closed.

```java
Student s;
try (Session session = factory.openSession()) {
  s = session.find(Student.class, 2);
}
// session closed -> detached
```

Now `s` is no longer tracked.

❌ Dirty checking no longer works  
❌ Changes are not auto-saved

Detached entities typically need `merge()` if you want to push their state back into a new session.

***

# 4) What is a proxy object?

This is the part that confuses most people at first.

A **proxy object** is a **placeholder** Hibernate gives you instead of fully loading the real entity immediately.

It behaves like:

> “I know the entity id, and if you ask me for real fields later, I’ll go to the database then.”

That behavior is what powers **lazy loading**.

***

## Example with `getReference()`

```java
Student proxy = session.getReference(Student.class, 2);
```

At this moment, Hibernate may **not hit the database immediately**. Instead, it returns a proxy that stands in for the real `Student`. `getReference()` is the JPA-style way to obtain such a lazy reference, while legacy APIs like `load()` are part of the older Hibernate-specific style; Hibernate’s documentation for 7.2 emphasizes the Jakarta Persistence APIs and user guide as the primary modern references. [\[hibernate.org\]](https://hibernate.org/orm/documentation/7.2/), [\[docs.hibernate.org\]](https://docs.hibernate.org/stable/orm/userguide/html_single/)

Only when you access a non-identifier field like:

```java
proxy.getName();
```

Hibernate may issue the SQL query.

***

## Why proxies exist

To avoid unnecessary SQL.

If you only want to delete by id or set a relationship by id, fetching the whole row first can be wasteful.

***

# 5) Lazy loading vs eager loading

## Lazy loading

Load data **only when needed**.

Example:

```java
Student proxy = session.getReference(Student.class, 2);
// no SQL yet in many cases

String name = proxy.getName(); // SQL may happen here
```

***

## Eager loading

Load data **immediately**.

Example:

```java
Student student = session.find(Student.class, 2);
```

This usually loads the row immediately.

***

## Easy way to remember

*   **`find()`** → “Give me the real object now”
*   **`getReference()`** → “Give me a stand-in; load later if needed”

***

# 6) `find`, `getReference`, `get`, `load`, `merge`, `persist` — what each one really means

This is the part you’ll reuse constantly.

***

## `find()`

### Use when:

*   You want the real entity data
*   You plan to read/update fields now
*   You want a safe `null` if row does not exist

### Example

```java
Student s = session.find(Student.class, 2);
if (s != null) {
  s.setCity("Pune");
}
```

### Behavior

*   Returns the actual entity (managed/persistent)
*   Good for updates in the same session
*   Safe and clear

### Best practice

✅ **Use this as your default “read by id” method in Hibernate 7.x**

***

## `getReference()`

### Use when:

*   You only need a reference by id
*   You want lazy behavior
*   You want to avoid an immediate select
*   Great for delete or relationships

### Example

```java
Student proxy = session.getReference(Student.class, 2);
session.remove(proxy);
```

### Behavior

*   May return a proxy
*   May avoid SQL until needed
*   If the entity doesn’t really exist, you may discover that later when the proxy initializes or when the operation flushes

### Best practice

✅ Use for **delete-by-id optimization** or **setting associations by id**
⚠️ Don’t use if you immediately need actual field values anyway

***

## `get()`

This is the older Hibernate-specific style that behaves similarly to `find()` (real object, immediate fetch, `null` if missing). Since you already saw deprecation warnings in your Hibernate 7.2.6 setup, the practical rule is simple:

✅ Prefer `find()` instead  
⚠️ Avoid writing new code with `get()`

***

## `load()`

This is the older Hibernate-specific style similar in spirit to `getReference()`.

It commonly returns a proxy and delays hitting the database until the object is initialized.

### Why you usually should not use it now

*   It is the older Hibernate-native style
*   In modern Hibernate/JPA-style code, `getReference()` is the cleaner replacement

✅ Prefer `getReference()`  
⚠️ Avoid writing new code with `load()`

***

## `persist()`

### Use when:

*   The object is **new**
*   You want to insert it into DB

### Example

```java
Student s = new Student();
s.setName("Rugved");
s.setCity("Mumbai");
session.persist(s);
```

### Meaning

“Make this new object persistent.”

### Best practice

✅ Use for **INSERT**
❌ Not for updating an entity you already loaded in the same session

***

## `merge()`

### Use when:

*   You have a **detached** object
*   You want to copy its state into the current session

### Example

```java
Student detached = new Student();
detached.setId(2);
detached.setName("Rugved Raorane");
detached.setCity("Nagpur");

Student managed = session.merge(detached);
```

### The nuance that many people miss

`merge()` returns the **managed copy**. The passed object itself does not become the managed instance in the session. Tutorials that explain Session as the persistence context emphasize the distinction between managed vs detached entities and why `merge()` exists for detached state.

So if you do:

```java
session.merge(detached);
```

without keeping the return value, Hibernate still works, but conceptually the *managed* instance is the return value.

### Best practice

✅ Use `merge()` only for **detached objects**
❌ Don’t call `merge()` on an entity you just got from `find()` in the same session

***

# 7) The exact update templates you should remember

This is probably the most useful part.

***

## Template A — Update existing row in the same session (most common)

```java
Transaction tx = null;

try (Session session = HibernateUtil.getSessionFactory().openSession()) {
  tx = session.beginTransaction();

  Student student = session.find(Student.class, id);

  if (student == null) {
    tx.rollback();
    System.out.println("Not found");
    return;
  }

  // mutate managed entity
  student.setName(newName);
  student.setCity(newCity);

  tx.commit(); // Hibernate updates automatically
} catch (Exception e) {
  if (tx != null && tx.isActive()) {
    tx.rollback();
  }
  e.printStackTrace();
}
```

### Use this when:

*   You have the id
*   You want to update fields
*   You are working inside one session

### This is your default update pattern ✅

***

## Template B — Update detached entity (less common, but important)

```java
Transaction tx = null;

try (Session session = HibernateUtil.getSessionFactory().openSession()) {
  tx = session.beginTransaction();

  Student detached = new Student();
  detached.setId(2);
  detached.setName("Rugved Raorane");
  detached.setCity("Nagpur");

  Student managed = session.merge(detached);

  tx.commit();
} catch (Exception e) {
  if (tx != null && tx.isActive()) {
    tx.rollback();
  }
  e.printStackTrace();
}
```

### Use this when:

*   Object came from another layer / old session / DTO mapping
*   Session that originally loaded it is already gone

***

## Template C — Insert new row

```java
Transaction tx = null;

try (Session session = HibernateUtil.getSessionFactory().openSession()) {
  tx = session.beginTransaction();

  Student student = new Student();
  student.setName("Rugved");
  student.setCity("Mumbai");

  session.persist(student);

  tx.commit();
} catch (Exception e) {
  if (tx != null && tx.isActive()) {
    tx.rollback();
  }
  e.printStackTrace();
}
```

### Use this when:

*   Object is brand new
*   No row exists yet

***

## Template D — Delete by id, safest version

```java
Transaction tx = null;

try (Session session = HibernateUtil.getSessionFactory().openSession()) {
  tx = session.beginTransaction();

  Student student = session.find(Student.class, id);

  if (student == null) {
    tx.rollback();
    System.out.println("Not found");
    return;
  }

  session.remove(student);

  tx.commit();
} catch (Exception e) {
  if (tx != null && tx.isActive()) {
    tx.rollback();
  }
  e.printStackTrace();
}
```

### Use this when:

*   You want existence check
*   You may want to log/read object before deleting

***

## Template E — Delete by id, optimized version

```java
Transaction tx = null;

try (Session session = HibernateUtil.getSessionFactory().openSession()) {
  tx = session.beginTransaction();

  Student ref = session.getReference(Student.class, id);
  session.remove(ref);

  tx.commit();
} catch (Exception e) {
  if (tx != null && tx.isActive()) {
    tx.rollback();
  }
  e.printStackTrace();
}
```

### Use this when:

*   You already know the row exists
*   You want to avoid an unnecessary select
*   You don’t need the entity data first

***

# 8) Level 1 cache vs Level 2 cache

Hibernate has multiple layers of caching.

***

## Level 1 Cache (L1)

This is the **Session cache**, also called the **persistence context**, and it is always enabled. If you load the same entity by id twice in one session, Hibernate returns the same managed instance from the session cache instead of hitting the database again. [\[docs.hibernate.org\]](https://docs.hibernate.org/stable/orm/userguide/html_single/), [\[baeldung.com\]](https://www.baeldung.com/hibernate-second-level-cache), [\[github.com\]](https://github.com/hibernate/hibernate-orm/blob/main/documentation/src/main/asciidoc/userguide/chapters/caching/Caching.adoc)

### Example

```java
Student s1 = session.find(Student.class, 1); // DB hit
Student s2 = session.find(Student.class, 1); // from L1 cache
```

Inside the same session:

```java
s1 == s2   // true
```

### Best practice

✅ Keep sessions short  
✅ Let Hibernate use L1 cache naturally  
❌ Don’t keep sessions open forever

***

## Level 2 Cache (L2)

This is **SessionFactory-scoped**, shared across multiple sessions, and is optional/configurable. Hibernate can integrate with cache providers such as JCache/Infinispan, and the official documentation notes that second-level cache is not aware of out-of-band database changes unless you design for that (for example, TTL/expiration strategies). [\[baeldung.com\]](https://www.baeldung.com/hibernate-second-level-cache), [\[github.com\]](https://github.com/hibernate/hibernate-orm/blob/main/documentation/src/main/asciidoc/userguide/chapters/caching/Caching.adoc)

### When L2 cache helps

*   Read-heavy applications
*   Reference/master data
*   Frequently reused entities that change rarely

### When to be careful

*   Data changes often
*   Other apps write directly to the same database
*   You don’t have a clear cache invalidation strategy

### Best practice

✅ Use L2 cache only when profiling shows benefit  
✅ Great for read-mostly data  
⚠️ Don’t turn it on blindly everywhere

***

# 9) Best practices to remember

Here’s the short list I’d want you to actually memorize.

***

## A) Default read/update rule

If you want to update an entity **in the same session**, do this:

```java
Student s = session.find(Student.class, id);
if (s != null) {
  // modify fields
}
tx.commit();
```

✅ This is the standard Hibernate update template.

***

## B) Do **not** call `merge()` after `find()` in the same session

This is a very common beginner mistake.

Bad:

```java
Student s = session.find(Student.class, id);
s.setCity("Pune");
session.merge(s); // unnecessary
```

Good:

```java
Student s = session.find(Student.class, id);
s.setCity("Pune");
tx.commit();
```

***

## C) Use `persist()` for new objects

Not for updates.

***

## D) Use `merge()` only for detached objects

If the entity came from another session, API layer, or old request, `merge()` may be appropriate.

***

## E) Use `getReference()` only when you really want lazy / proxy behavior

Good:

*   delete by id
*   set a relationship by id
*   avoid select

Not good:

*   when you immediately need actual fields

***

## F) Commit inside the try block, before session closes

Correct:

```java
try (Session session = ...) {
  tx = session.beginTransaction();
  ...
  tx.commit();
}
```

Wrong:

```java
try (Session session = ...) {
  ...
} finally {
  tx.commit(); // bad: session may already be closed
}
```

***

## G) `SessionFactory` should live for the app lifetime

*   Create once
*   Reuse everywhere
*   Close once at shutdown

The first-level cache lives per `Session`, while second-level cache is tied to the `SessionFactory`; that’s why the session factory is the heavyweight, long-lived object in a Hibernate app. [\[baeldung.com\]](https://www.baeldung.com/hibernate-second-level-cache), [\[github.com\]](https://github.com/hibernate/hibernate-orm/blob/main/documentation/src/main/asciidoc/userguide/chapters/caching/Caching.adoc)

***

## H) Prefer null-safe comparisons

Instead of:

```java
student.getName().equalsIgnoreCase("Rugved")
```

Prefer:

```java
"Rugved".equalsIgnoreCase(student.getName())
```

Safer if DB column can be null.

***

## I) Add optimistic locking for real apps

If multiple users may update the same row, add a `@Version` field.

Example:

```java
@Version
private int version;
```

This helps avoid silent lost updates.

***

# 10) The “what should I use?” cheat sheet

Use this as your memory shortcut.

***

## Want to read/update an entity right now?

Use:

```java
session.find(Student.class, id)
```

***

## Want to insert a new entity?

Use:

```java
session.persist(student)
```

***

## Want to update a detached entity?

Use:

```java
session.merge(detachedStudent)
```

***

## Want to delete by id and avoid an extra select?

Use:

```java
session.getReference(Student.class, id)
session.remove(ref)
```

***

## Want modern Hibernate 7-style code?

Prefer:

*   `find()`
*   `getReference()`
*   `persist()`
*   `merge()`
*   `remove()`

Avoid new code with:

*   `get()`
*   `load()`
*   old Hibernate-specific patterns unless you have a specific reason

***

# 11) A clean “standard template” for optimized CRUD

This is the template you can keep mentally.

***

## CREATE

```java
open session
begin transaction
new entity
persist(entity)
commit
```

***

## READ

```java
open session
find(Entity.class, id)
if null -> not found
else use entity
close session
```

***

## UPDATE (same session)

```java
open session
begin transaction
find(Entity.class, id)
if null -> rollback / handle not found
else modify entity
commit
```

***

## UPDATE (detached)

```java
open session
begin transaction
merge(detachedEntity)
commit
```

***

## DELETE (safe)

```java
open session
begin transaction
find(Entity.class, id)
if null -> rollback / not found
else remove(entity)
commit
```

***

## DELETE (optimized)

```java
open session
begin transaction
getReference(Entity.class, id)
remove(proxy)
commit
```

***

# 12) Final “tutorial summary” to remember

If you remember only this, you’ll already write much better Hibernate code:

### Golden rules

1.  **`find()` is your default read/update method**
2.  **`persist()` is for new objects**
3.  **`merge()` is for detached objects**
4.  **`getReference()` is for proxy/lazy/id-only use cases**
5.  **Managed entities auto-update on commit**
6.  **Level 1 cache = Session**
7.  **Level 2 cache = SessionFactory (optional)**
8.  **Commit before session closes**
9.  **Create SessionFactory once, close it once**

***
