package com.example.dungeon.core;

import com.example.dungeon.model.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.*;
import java.util.stream.Collectors;

public class Game {
    private final GameState state = new GameState();
    private final Map<String, Command> commands = new LinkedHashMap<>();
    private final Map<String, String> commandDescriptions = new LinkedHashMap<>();

    static {
        WorldInfo.touch("Game");
    }

    public Game() {
        registerCommands();
        registerCommandDescriptions();
        bootstrapWorld();
    }

    private void registerCommandDescriptions() {
        commandDescriptions.put("help", "help [команда] - Список всех команд или описание конкретной команды");
        commandDescriptions.put("gc-stats", "gc-stats - Показать статистику использования памяти JVM");
        commandDescriptions.put("look", "look - Осмотреть текущую комнату");
        commandDescriptions.put("move", "move <north|south|east|west> - Переместиться в указанном направлении");
        commandDescriptions.put("take", "take <название предмета> - Взять предмет из комнаты");
        commandDescriptions.put("inventory", "inventory - Показать инвентарь (группировка по типам предметов)");
        commandDescriptions.put("use", "use <название предмета> - Использовать предмет из инвентаря");
        commandDescriptions.put("fight", "fight - Начать бой с монстром в текущей комнате");
        commandDescriptions.put("save", "save - Сохранить текущее состояние игры");
        commandDescriptions.put("load", "load - Загрузить последнее сохранение");
        commandDescriptions.put("scores", "scores - Показать таблицу лидеров (топ-10)");
        commandDescriptions.put("about", "about - Информация о текущем состоянии игрока");
        commandDescriptions.put("exit", "exit - Выйти из игры");
    }

    private void registerCommands() {
        commands.put("help", (ctx, a) -> {
            if (a.isEmpty()) {
                // Вывод списка всех команд с описанием
                System.out.println("=== Доступные команды ===");
                commandDescriptions.forEach((cmd, desc) -> {
                    System.out.println("- " + desc);
                });
                System.out.println("\nПримеры использования:");
                System.out.println("  move north - перейти на север");
                System.out.println("  take Малое зелье - взять зелье");
                System.out.println("  use Деревянный меч - использовать меч");
                System.out.println("  help move - подробнее о команде move");
            } else {
                // Вывод описания конкретной команды
                String specificCmd = a.get(0).toLowerCase(Locale.ROOT);
                String description = commandDescriptions.get(specificCmd);
                if (description != null) {
                    System.out.println("=== " + specificCmd + " ===");
                    System.out.println(description);
                    
                    // Дополнительные примеры для конкретных команд
                    switch (specificCmd) {
                        case "move" -> {
                            System.out.println("\nПримеры:");
                            System.out.println("  move north - перейти на север");
                            System.out.println("  move south - перейти на юг");
                            System.out.println("  move east - перейти на восток");
                            System.out.println("  move west - перейти на запад");
                        }
                        case "take" -> {
                            System.out.println("\nПримеры:");
                            System.out.println("  take Малое зелье - взять малое зелье");
                            System.out.println("  take Деревянный меч - взять деревянный меч");
                            System.out.println("  take Ключ - взять ключ");
                        }
                        case "use" -> {
                            System.out.println("\nПримеры:");
                            System.out.println("  use Малое зелье - выпить малое зелье (+5 HP)");
                            System.out.println("  use Деревянный меч - экипировать меч (+2 атаки)");
                            System.out.println("  use Ключ - использовать ключ");
                        }
                        case "fight" -> {
                            System.out.println("\nОсобенности:");
                            System.out.println("  - Бой проходит пошагово");
                            System.out.println("  - Игрок и монстр атакуют по очереди");
                            System.out.println("  - При победе монстр исчезает и может выпасть лут");
                            System.out.println("  - При смерти игрока игра завершается");
                        }
                        case "inventory" -> {
                            System.out.println("\nОсобенности:");
                            System.out.println("  - Предметы группируются по типам");
                            System.out.println("  - Показывает количество каждого типа");
                            System.out.println("  - Сортировка по алфавиту");
                        }
                    }
                } else {
                    System.out.println("Команда не найдена: " + specificCmd);
                    System.out.println("Используйте 'help' для списка всех команд");
                }
            }
        });
        
        commands.put("gc-stats", (ctx, a) -> {
            Runtime rt = Runtime.getRuntime();
            long free = rt.freeMemory(), total = rt.totalMemory(), used = total - free;
            System.out.println("=== Статистика памяти ===");
            System.out.println("Использовано: " + (used / 1024 / 1024) + " MB");
            System.out.println("Свободно: " + (free / 1024 / 1024) + " MB");
            System.out.println("Всего: " + (total / 1024 / 1024) + " MB");
            System.out.println("Максимум: " + (rt.maxMemory() / 1024 / 1024) + " MB");
        });
        
        commands.put("look", (ctx, a) -> {
            Room current = ctx.getCurrent();
            System.out.println("=== " + current.getName() + " ===");
            System.out.println(current.describe());
        });
        
        commands.put("move", (ctx, a) -> {
            if (a.isEmpty()) {
                throw new InvalidCommandException("Укажите направление: north, south, east, west\n" +
                                                "Пример: move north");
            }
            String direction = a.get(0).toLowerCase(Locale.ROOT);
            Room current = ctx.getCurrent();
            Room nextRoom = current.getNeighbors().get(direction);
            
            if (nextRoom == null) {
                String availableExits = String.join(", ", current.getNeighbors().keySet());
                throw new InvalidCommandException("Нет выхода в направлении: " + direction + 
                                                "\nДоступные выходы: " + 
                                                (availableExits.isEmpty() ? "нет" : availableExits));
            }
            
            ctx.setCurrent(nextRoom);
            System.out.println("Вы перешли в: " + nextRoom.getName());
            System.out.println(nextRoom.describe());
        });
        
        commands.put("take", (ctx, a) -> {
            if (a.isEmpty()) {
                throw new InvalidCommandException("Укажите название предмета\n" +
                                                "Пример: take Малое зелье");
            }
            
            String itemName = String.join(" ", a);
            Room current = ctx.getCurrent();
            Player player = ctx.getPlayer();
            
            if (current.getItems().isEmpty()) {
                throw new InvalidCommandException("В этой комнате нет предметов");
            }
            
            Optional<Item> foundItem = current.getItems().stream()
                    .filter(item -> item.getName().equalsIgnoreCase(itemName))
                    .findFirst();
                    
            if (foundItem.isPresent()) {
                Item item = foundItem.get();
                current.getItems().remove(item);
                player.getInventory().add(item);
                System.out.println("✓ Взято: " + item.getName());
            } else {
                String availableItems = current.getItems().stream()
                        .map(Item::getName)
                        .collect(Collectors.joining(", "));
                throw new InvalidCommandException("Предмет не найден: '" + itemName + "'\n" +
                                                "Доступные предметы: " + availableItems);
            }
        });
        
        commands.put("inventory", (ctx, a) -> {
            Player player = ctx.getPlayer();
            List<Item> inventory = player.getInventory();
            
            if (inventory.isEmpty()) {
                System.out.println("🎒 Инвентарь пуст");
                return;
            }
            
            System.out.println("=== ИНВЕНТАРЬ ===");
            System.out.println("Всего предметов: " + inventory.size());
            
            // Группировка по типу предмета с использованием Stream API
            Map<String, List<Item>> groupedItems = inventory.stream()
                    .collect(Collectors.groupingBy(item -> item.getClass().getSimpleName()));
            
            // Сортировка по названию типа и вывод
            groupedItems.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> {
                        String type = entry.getKey();
                        List<Item> items = entry.getValue();
                        
                        // Сортировка предметов по имени
                        List<String> sortedItemNames = items.stream()
                                .map(Item::getName)
                                .sorted()
                                .collect(Collectors.toList());
                        
                        String typeIcon = switch (type) {
                            case "Potion" -> "🧪";
                            case "Weapon" -> "⚔️";
                            case "Key" -> "🔑";
                            default -> "📦";
                        };
                        
                        System.out.println(typeIcon + " " + type + " (" + items.size() + "): " + 
                                String.join(", ", sortedItemNames));
                    });
        });
        
        commands.put("use", (ctx, a) -> {
            if (a.isEmpty()) {
                throw new InvalidCommandException("Укажите название предмета\n" +
                                                "Пример: use Малое зелье");
            }
            
            String itemName = String.join(" ", a);
            Player player = ctx.getPlayer();
            
            if (player.getInventory().isEmpty()) {
                throw new InvalidCommandException("Инвентарь пуст");
            }
            
            Optional<Item> foundItem = player.getInventory().stream()
                    .filter(item -> item.getName().equalsIgnoreCase(itemName))
                    .findFirst();
                    
            if (foundItem.isPresent()) {
                Item item = foundItem.get();
                System.out.println("🔄 Используется: " + item.getName());
                item.apply(ctx);
            } else {
                String availableItems = player.getInventory().stream()
                        .map(Item::getName)
                        .collect(Collectors.joining(", "));
                throw new InvalidCommandException("Предмет не найден в инвентаре: '" + itemName + "'\n" +
                                                "Доступные предметы: " + availableItems);
            }
        });
        
        commands.put("fight", (ctx, a) -> {
            Room current = ctx.getCurrent();
            Player player = ctx.getPlayer();
            Monster monster = current.getMonster();
            
            if (monster == null) {
                throw new InvalidCommandException("В этой комнате нет монстров для боя");
            }
            
            System.out.println("⚔️ Начинается бой с " + monster.getName() + " (ур. " + monster.getLevel() + ")");
            System.out.println("Ваше HP: " + player.getHp() + ", HP монстра: " + monster.getHp());
            
            int round = 1;
            // Пошаговый бой
            while (player.getHp() > 0 && monster.getHp() > 0) {
                System.out.println("\n--- Раунд " + round + " ---");
                
                // Ход игрока
                int playerDamage = player.getAttack();
                monster.setHp(monster.getHp() - playerDamage);
                System.out.println("Вы бьёте " + monster.getName() + " на " + playerDamage + 
                                 ". HP монстра: " + Math.max(0, monster.getHp()));
                
                if (monster.getHp() <= 0) {
                    System.out.println("\n🎉 " + monster.getName() + " побеждён!");
                    // Монстр выпадает как лут
                    if (monster.getLevel() > 1) {
                        current.getItems().add(new Potion("Большое зелье", 10));
                        System.out.println("💎 Из монстра выпало: Большое зелье");
                    }
                    current.setMonster(null);
                    ctx.addScore(10 * monster.getLevel()); // Бонус за победу
                    System.out.println("➕ Получено очков: " + (10 * monster.getLevel()));
                    break;
                }
                
                // Ход монстра
                int monsterDamage = monster.getLevel();
                player.setHp(player.getHp() - monsterDamage);
                System.out.println(monster.getName() + " отвечает на " + monsterDamage + 
                                 ". Ваше HP: " + Math.max(0, player.getHp()));
                
                if (player.getHp() <= 0) {
                    System.out.println("\n💀 Вы погибли! Игра окончена.");
                    System.out.println("Ваш финальный счёт: " + ctx.getScore());
                    System.exit(0);
                }
                
                round++;
            }
        });
        
        commands.put("save", (ctx, a) -> {
            SaveLoad.save(ctx);
            System.out.println("💾 Игра сохранена");
        });
        
        commands.put("load", (ctx, a) -> {
            SaveLoad.load(ctx);
            System.out.println("📂 Игра загружена");
            System.out.println("Текущая комната: " + ctx.getCurrent().getName());
        });
        
        commands.put("scores", (ctx, a) -> {
            System.out.println("🏆 Таблица лидеров");
            SaveLoad.printScores();
        });
        
        commands.put("about", (ctx, a) -> {
            Player player = ctx.getPlayer();
            System.out.println("=== ИНФОРМАЦИЯ ОБ ИГРОКЕ ===");
            System.out.println("👤 Имя: " + player.getName());
            System.out.println("❤️ Здоровье: " + player.getHp() + " HP");
            System.out.println("⚔️ Атака: " + player.getAttack());
            System.out.println("🎯 Текущий счёт: " + ctx.getScore());
            System.out.println("🎒 Размер инвентаря: " + player.getInventory().size() + " предметов");
            System.out.println("📍 Текущая локация: " + ctx.getCurrent().getName());
        });
        
        commands.put("exit", (ctx, a) -> {
            System.out.println("👋 Спасибо за игру! До свидания!");
            System.out.println("Ваш финальный счёт: " + ctx.getScore());
            System.exit(0);
        });
    }

    private void bootstrapWorld() {
        Player hero = new Player("Герой", 20, 5);
        state.setPlayer(hero);

        Room square = new Room("Площадь", "Каменная площадь с фонтаном.");
        Room forest = new Room("Лес", "Шелест листвы и птичий щебет.");
        Room cave = new Room("Пещера", "Темно и сыро.");
        
        // Создаём связи между комнатами
        square.getNeighbors().put("north", forest);
        forest.getNeighbors().put("south", square);
        forest.getNeighbors().put("east", cave);
        cave.getNeighbors().put("west", forest);

        // Добавляем предметы и монстров
        forest.getItems().add(new Potion("Малое зелье", 5));
        forest.getItems().add(new Weapon("Деревянный меч", 2));
        forest.setMonster(new Monster("Волк", 1, 8));
        
        cave.getItems().add(new Potion("Большое зелье", 10));
        cave.setMonster(new Monster("Гоблин", 2, 12));

        state.setCurrent(square);
    }

    public void run() {
        System.out.println("🎮 DungeonMini - КОНСОЛЬНАЯ RPG ИГРА");
        System.out.println("=====================================");
        System.out.println("Введите 'help' для списка команд");
        System.out.println("Введите 'help <команда>' для подробной справки");
        System.out.println("=====================================");
        
        try (BufferedReader in = new BufferedReader(new InputStreamReader(System.in))) {
            while (true) {
                System.out.print("\n> ");
                String line = in.readLine();
                if (line == null) break;
                line = line.trim();
                if (line.isEmpty()) continue;
                List<String> parts = Arrays.asList(line.split("\\s+"));
                String cmd = parts.get(0).toLowerCase(Locale.ROOT);
                List<String> args = parts.subList(1, parts.size());
                Command c = commands.get(cmd);
                try {
                    if (c == null) throw new InvalidCommandException("Неизвестная команда: " + cmd + 
                                                                   "\nВведите 'help' для списка команд");
                    c.execute(state, args);
                    state.addScore(1); // Начисляем очки за каждую команду
                } catch (InvalidCommandException e) {
                    System.out.println("❌ Ошибка: " + e.getMessage());
                } catch (Exception e) {
                    System.out.println("💥 Непредвиденная ошибка: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.out.println("Ошибка ввода/вывода: " + e.getMessage());
        }
    }
}