# Lične finansije – backend (Spring Boot)

Bekend aplikacije za vođenje evidencije o prihodima, troškovima, novčanicima i ciljevima štednje.

## Pokretanje

```
./mvnw spring-boot:run        (Windows: mvnw.cmd spring-boot:run)
./mvnw test                   pokreće integracione testove
```

- Server: `http://localhost:8080`
- H2 konzola: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:file:./data/mojabaza`, korisnik `root`, bez lozinke)
- Baza se čuva u folderu `./data`. Ako posle izmene modela dobiješ grešku pri pokretanju, obriši taj folder.

Pri prvom pokretanju automatski se kreiraju:

| Šta | Podaci |
|---|---|
| Administrator | `admin` / `admin123` |
| Demo korisnik | `pera` / `pera123` (novčanici, transakcije, ponavljajuće stavke, cilj štednje) |
| Valute | EUR, RSD, USD, CHF, GBP |
| Predefinisane kategorije | Hrana, Zabava, Domaćinstvo, Investicije, Prevoz, Zdravlje, Računi, Plata, Honorari, Pokloni |

Demo korisnik se isključuje sa `app.demo-podaci=false`.

## Autentifikacija

`POST /api/auth/prijava` vraća `{token, korisnik}` i postavlja HttpOnly kolačić `token`.
Frontend može da koristi kolačić (`fetch(..., {credentials: "include"})`) ili zaglavlje
`Authorization: Bearer <token>`. Dozvoljeni origini za CORS su u `app.cors.dozvoljeni-origini`.

Sve greške imaju isti oblik: `{"status": 400, "poruka": "...", "polja": {"iznos": "..."}, "vreme": "..."}`.

## Valute i konverzija

`Valuta.vrednost` znači koliko jedinica te valute vredi 1 EUR (EUR = 1, RSD = 117.2).
Konverzija: `iznos / vrednostIz * vrednostU`, npr. 1 EUR → 117.20 RSD.

## Endpointi

### Javno (1)
| Metoda | Putanja | Opis |
|---|---|---|
| GET | `/api/javno/broj-korisnika` | `{brojKorisnika}` |
| GET | `/api/valute` | lista valuta |
| POST | `/api/auth/registracija` | `{ime, prezime, korisnickoIme, mejl, lozinka, datumRodjenja?, valutaId?}` |
| POST | `/api/auth/prijava` | `{korisnickoIme (ili mejl), lozinka}` |
| POST | `/api/auth/odjava` | briše kolačić |

### Profil (2.7)
| Metoda | Putanja | Opis |
|---|---|---|
| GET / PUT | `/api/profil` | pregled / izmena `{ime, prezime, korisnickoIme, mejl, datumRodjenja, valutaId}` |
| PUT | `/api/profil/lozinka` | `{staraLozinka, novaLozinka}` |
| POST | `/api/profil/slika` | multipart, polje `slika`; slika je zatim dostupna na `/uploads/profilne/...` |

### Novčanici (2.1)
| Metoda | Putanja | Opis |
|---|---|---|
| GET | `/api/novcanici?arhiviran=false` | lista (bez parametra → svi) |
| GET | `/api/novcanici/stanje` | ukupno i pojedinačno stanje u valuti korisnika |
| GET | `/api/novcanici/{id}` | jedan novčanik |
| GET | `/api/novcanici/{id}/transakcije` | transakcije novčanika (filteri + paginacija) |
| POST / PUT | `/api/novcanici`, `/api/novcanici/{id}` | `{naziv, pocetnoStanje, valutaId, stedni}` |
| DELETE | `/api/novcanici/{id}` | brisanje (zajedno sa transakcijama) |
| PUT | `/api/novcanici/{id}/arhiviraj`, `/aktiviraj` | arhiviranje |

### Transakcije (2.2, 2.3)
| Metoda | Putanja | Opis |
|---|---|---|
| GET | `/api/transakcije` | filteri, sortiranje, paginacija (vidi dole) |
| GET | `/api/transakcije/{id}` | jedna transakcija |
| POST | `/api/transakcije` | `{naziv, iznos, tip: PRIHOD/TROSAK, kategorijaId, novcanikId, datumTransakcije?, ponavljajuca, ucestalost?}` |
| PUT | `/api/transakcije/{id}` | izmena (stanje novčanika se preračunava) |
| DELETE | `/api/transakcije/{id}` | brisanje (stanje se vraća) |
| POST | `/api/transakcije/transfer` | `{iznos, izNovcanikId, uNovcanikId, naziv?, datumTransakcije?, ponavljajuca, ucestalost?}` |
| GET | `/api/transakcije/ponavljajuce` | ponavljajuće transakcije |
| PUT | `/api/transakcije/{id}/ponavljanje` | `{aktivno: false}` isključuje ponavljanje, `{aktivno: true, ucestalost?}` ga uključuje |

Učestalost: `DNEVNA, NEDELJNA, MESECNA, KVARTALNA, GODISNJA`. Scheduler svakog minuta generiše
dospele transakcije. Ako se ponavljajuća transakcija unese sa datumom u prošlosti, propušteni
termini se generišu odmah.

**Filteri** (query parametri, svi opcioni):
`novcanikId, kategorijaId, kategorijaNaziv, tip, datumOd, datumDo, minIznos, maxIznos, pretraga, ponavljajuca`.
Pregled po periodu: `period=DAN|NEDELJA|MESEC|KVARTAL|GODINA&datum=2025-03-15`.
Sortiranje: `sortiraj=datum|iznos&smer=asc|desc`. Paginacija: `stranica=0&velicina=20`.
Odgovor: `{sadrzaj, stranica, velicina, ukupnoElemenata, ukupnoStranica}`.

### Kategorije (2.4)
| Metoda | Putanja | Opis |
|---|---|---|
| GET | `/api/kategorije?tip=TROSAK` | kategorije korisnika |
| POST / PUT | `/api/kategorije`, `/api/kategorije/{id}` | `{naziv, tip}` |
| DELETE | `/api/kategorije/{id}` | samo ako kategorija nema transakcija |

Svaki novi korisnik dobija sopstvene kopije aktivnih predefinisanih kategorija. Zato izmene
vidi samo on, i nijedan korisnik ne može da promeni globalnu kategoriju.

### Ciljevi štednje (2.5)
| Metoda | Putanja | Opis |
|---|---|---|
| GET | `/api/ciljevi`, `/api/ciljevi/{id}` | cilj sa procentom, preostalim iznosom i potrebnom mesečnom uplatom |
| GET | `/api/ciljevi/{id}/napredak` | tačke `{datum, stanje}` za grafik |
| POST | `/api/ciljevi` | `{naziv, ciljniIznos, rok, novcanikId}` ili `{..., noviNovcanik: {naziv, pocetnoStanje, valutaId}}` |
| PUT / DELETE | `/api/ciljevi/{id}` | izmena / brisanje (novčanik ostaje) |

Uplata na cilj je obična transakcija: PRIHOD na štedni novčanik ili transfer na njega.

### Statistika (2.6)
Svi endpointi primaju iste filtere kao lista transakcija.

| Metoda | Putanja | Opis |
|---|---|---|
| GET | `/api/statistika/pregled?grupisanje=MESEC` | prihodi/troškovi po DAN/NEDELJA/MESEC/KVARTAL/GODINA |
| GET | `/api/statistika/po-kategorijama?tip=TROSAK` | sume i procenti po kategorijama |
| GET | `/api/statistika/top-troskovi` | top 10 troškova |
| GET | `/api/statistika/stanje` | ukupno i pojedinačno stanje |

### Administrator (3), samo uloga ADMINISTRATOR
| Metoda | Putanja | Opis |
|---|---|---|
| GET | `/api/admin/korisnici?pretraga=` | lista korisnika |
| GET | `/api/admin/korisnici/{id}` | jedan korisnik |
| PUT | `/api/admin/korisnici/{id}/blokiraj`, `/odblokiraj` | blokiranje (3.1) |
| GET | `/api/admin/korisnici/{id}/transakcije` | transakcije korisnika |
| GET / POST | `/api/admin/korisnici/{id}/beleske` | interne beleške `{sadrzaj}` |
| PUT / DELETE | `/api/admin/beleske/{id}` | izmena / brisanje beleške |
| GET / POST | `/api/admin/kategorije` | predefinisane kategorije (3.2) |
| PUT / DELETE | `/api/admin/kategorije/{id}` | izmena / brisanje (postojeći korisnici zadržavaju kopiju) |
| PUT | `/api/admin/kategorije/{id}/deaktiviraj`, `/aktiviraj` | neaktivnu kategoriju novi korisnici ne dobijaju |
| POST / PUT / DELETE | `/api/admin/valute`, `/api/admin/valute/{id}` | valute i kursna lista `{naziv, vrednost}` (3.3) |
| GET | `/api/admin/valute/predlog?naziv=USD` | bonus: predlog kursa sa frankfurter.dev (RSD nije podržan) |
| GET | `/api/admin/transakcije` | sve transakcije, filteri + `korisnikId`, sortiranje po datumu/iznosu (3.4) |
| GET | `/api/admin/dashboard` | broj korisnika, aktivni korisnici, prosek i ukupno novca (EUR), top 10 za 30 dana i za 2 minuta (3.5) |
