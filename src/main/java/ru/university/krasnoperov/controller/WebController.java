package ru.university.krasnoperov.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.university.krasnoperov.exception.*;
import ru.university.krasnoperov.model.User;
import ru.university.krasnoperov.service.FotoService;
import ru.university.krasnoperov.service.ProfileSevice;
import ru.university.krasnoperov.service.RelationService;

import java.io.IOException;
import java.util.*;

@Controller
public class WebController {
    private final ProfileSevice profiles;
    private final RelationService relations;
    private final FotoService photos;

    public WebController(ProfileSevice profiles, RelationService relations, FotoService photos) {
        this.profiles = profiles;
        this.relations = relations;
        this.photos = photos;
    }

    public record Card(User user, int theme, String initials, String age) {
        static Card of(User user, int index) {
            StringBuilder letters = new StringBuilder();
            Arrays.stream(user.getName().strip().split("\\s+")).limit(2)
                    .forEach(word -> letters.appendCodePoint(word.codePointAt(0)));
            int n = user.getAge();
            String suffix = n % 100 >= 11 && n % 100 <= 14 ? "лет" : switch (n % 10) {
                case 1 -> "год";
                case 2, 3, 4 -> "года";
                default -> "лет";
            };
            return new Card(user, index % 4, letters.toString().toUpperCase(Locale.ROOT), n + " " + suffix);
        }
    }

    public record Photo(String name, Integer likes, boolean liked) {}

    private User find(UUID id) {
        return profiles.getUserById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    private UUID active(HttpSession session) {
        UUID id = (UUID) session.getAttribute("viewer");
        if (id == null) throw new InvalidInputException("Сначала выберите профиль.");
        return id;
    }

    @ModelAttribute("me")
    public User viewer(HttpSession session) {
        UUID id = (UUID) session.getAttribute("viewer");
        return id == null ? null : profiles.getUserById(id).orElse(null);
    }

    @GetMapping({"/", "/index.html"})
    public String people(@RequestParam(defaultValue = "people") String tab,
                         @RequestParam(defaultValue = "") String q, Model model) {
        User me = (User) model.getAttribute("me");
        boolean links = Set.of("following", "friends", "blocked").contains(tab);
        if (links && me == null) return "redirect:/?tab=choose";
        Set<UUID> follows = me == null ? Set.of() : new HashSet<>(relations.getFollowers(me.getId()));
        Set<UUID> blocked = me == null ? Set.of() : new HashSet<>(relations.getBL(me.getId()));
        Set<UUID> friends = new HashSet<>();
        for (UUID id : follows) {
            if (relations.isFriends(me.getId(), id)) friends.add(id);
        }
        List<Card> cards = new ArrayList<>();
        List<User> users = profiles.getAllUsers();
        String query = q.strip().toLowerCase(Locale.ROOT);
        for (int i = 0; i < users.size(); i++) {
            User user = users.get(i);
            boolean visible = switch (tab) {
                case "following" -> follows.contains(user.getId());
                case "friends" -> friends.contains(user.getId());
                case "blocked" -> blocked.contains(user.getId());
                default -> true;
            };
            if (visible && user.getName().toLowerCase(Locale.ROOT).contains(query)) {
                cards.add(Card.of(user, i));
            }
        }
        model.addAttribute("cards", cards);
        model.addAttribute("tab", tab);
        model.addAttribute("links", links);
        model.addAttribute("q", q);
        model.addAttribute("friends", friends);
        model.addAttribute("follows", follows);
        model.addAttribute("blocked", blocked);
        return "people";
    }

    @GetMapping("/mine")
    public String mine(Model model) {
        User me = (User) model.getAttribute("me");
        return me == null ? "redirect:/?tab=choose" : "redirect:/profile/" + me.getId();
    }

    @PostMapping("/choose")
    public String choose(@RequestParam UUID id, HttpSession session) {
        session.setAttribute("viewer", find(id).getId());
        return "redirect:/mine";
    }

    @GetMapping("/profile/{id}")
    public String profile(@PathVariable UUID id, Model model) {
        User user = find(id);
        User me = (User) model.getAttribute("me");
        UUID viewer = me == null ? null : me.getId();
        boolean own = id.equals(viewer);
        boolean other = viewer != null && !own;
        boolean subscribed = other && relations.getFollowers(viewer).contains(id);
        boolean friend = subscribed && relations.isFriends(viewer, id);
        boolean blocked = other && relations.getBL(viewer).contains(id);
        int theme = profiles.getAllUsers().stream().map(User::getId).toList().indexOf(id);
        List<Photo> album = new ArrayList<>();
        if (own || subscribed) {
            for (String name : photos.getFotos(viewer, id)) {
                Integer count = own || friend ? photos.getFotoLikes(viewer, id, name).orElse(0) : null;
                album.add(new Photo(name, count, friend && photos.hasLiked(viewer, id, name)));
            }
        }
        model.addAttribute("card", Card.of(user, theme));
        model.addAttribute("own", own);
        model.addAttribute("subscribed", subscribed);
        model.addAttribute("friend", friend);
        model.addAttribute("blocked", blocked);
        model.addAttribute("album", album);
        return "profile";
    }

    @GetMapping("/new")
    public String createForm() {
        return "editor";
    }

    @GetMapping("/edit")
    public String editForm(Model model) {
        if (model.getAttribute("me") == null) return "redirect:/?tab=choose";
        model.addAttribute("editing", true);
        return "editor";
    }

    @PostMapping("/new")
    public String create(@RequestParam String name, @RequestParam int age, @RequestParam boolean sex,
                         @RequestParam String zodiacSign, HttpSession session) {
        User user = profiles.createUser(new User(UUID.randomUUID(), name.strip(), sex, age,
                zodiacSign.isBlank() ? null : zodiacSign.strip()));
        session.setAttribute("viewer", user.getId());
        return "redirect:/mine";
    }

    @PostMapping("/edit")
    @Transactional
    public String edit(@RequestParam UUID id, @RequestParam String name, @RequestParam int age,
                       @RequestParam boolean sex, @RequestParam String zodiacSign, HttpSession session) {
        checkOwner(id, session);
        profiles.updateName(id, name.strip());
        profiles.updateAge(id, age);
        profiles.updateSex(id, sex);
        profiles.updateZodiacSign(id, zodiacSign.isBlank() ? "-" : zodiacSign.strip());
        return "redirect:/mine";
    }

    private void checkOwner(UUID id, HttpSession session) {
        if (!id.equals(active(session))) throw new InvalidInputException("Профиль изменился. Обновите страницу.");
    }

    @PostMapping("/profile/{id}/delete")
    public String delete(@PathVariable UUID id, HttpSession session) {
        checkOwner(id, session);
        var files = photos.albumFiles(id);
        profiles.deleteUser(id);
        photos.removeFiles(files);
        session.invalidate();
        return "redirect:/";
    }

    @PostMapping("/profile/{id}/relation")
    public String relation(@PathVariable UUID id, @RequestParam String action, HttpSession session) {
        UUID viewer = active(session);
        switch (action) {
            case "follow" -> relations.follow(viewer, id);
            case "unfollow" -> relations.unFollow(viewer, id);
            case "block" -> relations.addToBlackList(viewer, id);
            case "unblock" -> relations.removeFromBlackList(viewer, id);
            default -> throw new InvalidInputException("Неизвестное действие.");
        }
        return "redirect:/profile/" + id;
    }

    @PostMapping("/profile/{id}/upload")
    public String upload(@PathVariable UUID id, @RequestParam String name,
                         @RequestParam MultipartFile file, HttpSession session) throws IOException {
        checkOwner(id, session);
        if (!List.of("image/jpeg", "image/png", "image/webp", "image/gif").contains(
                Objects.toString(file.getContentType(), ""))) {
            throw new InvalidInputException("Выберите изображение JPEG, PNG, GIF или WebP.");
        }
        photos.uploadFoto(id, name.strip(), file);
        return "redirect:/mine";
    }

    @PostMapping("/profile/{id}/remove")
    public String remove(@PathVariable UUID id, @RequestParam String name, HttpSession session) {
        checkOwner(id, session);
        photos.deleteFoto(id, name);
        return "redirect:/mine";
    }

    @PostMapping("/profile/{id}/like")
    public String like(@PathVariable UUID id, @RequestParam String name, HttpSession session) {
        photos.rateFoto(active(session), id, name);
        return "redirect:/profile/" + id;
    }

    @ExceptionHandler({BusinessException.class, IOException.class, DatabaseException.class})
    public String failure(Exception error, Model model) {
        model.addAttribute("message", error instanceof BusinessException
                ? error.getMessage() : "Не удалось прочитать или сохранить данные.");
        return "failure";
    }
}
