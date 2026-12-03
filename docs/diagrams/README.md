# Діаграми РГР

Джерела діаграм виконано в Mermaid (`.mmd`), растрові версії — у PNG для вставки в пояснювальну записку.

| Файл | Призначення |
|---|---|
| `architecture.mmd` / `.png` | Шарова архітектура UI → ViewModel → Repository → Data/Platform |
| `class-ui.mmd` / `.png` | UML-фрагмент: MainActivity і ключові ViewModel |
| `class-data.mmd` / `.png` | UML-фрагмент: репозиторії та Room |
| `class-diagram.mmd` / `.png` | Повна UML-діаграма залежностей (довідково) |
| `er-stations.mmd` / `.png` | ER-фрагмент: станції та записи телеметрії |
| `er-forecast.mmd` / `.png` | ER-фрагмент: диспетчери та кеш прогнозів |
| `er-diagram.mmd` / `.png` | Повна ER-діаграма Room (довідково) |
| `navigation.mmd` / `.png` | Схема навігації: нижня панель і швидкі переходи |

У пояснювальній записці використано `architecture`, `class-ui`, `class-data`, `er-stations`, `er-forecast` і `navigation`; повні діаграми `class-diagram` та `er-diagram` додано як довідкові.

## Як перегенерувати

```bash
node render.js
```

Далі відкрити `render.html?d=<ключ>` у браузері, де ключ — `architecture`, `class-ui`, `class-data`, `class-diagram`, `er-stations`, `er-forecast`, `er-diagram` або `navigation`, і зберегти зображення. Сторінка завантажує Mermaid з CDN, тому потрібен доступ до `cdn.jsdelivr.net`.
