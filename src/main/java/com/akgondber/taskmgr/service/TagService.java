package com.akgondber.taskmgr.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.akgondber.taskmgr.model.AppUser;
import com.akgondber.taskmgr.model.Organization;
import com.akgondber.taskmgr.model.Role;
import com.akgondber.taskmgr.model.Tag;
import com.akgondber.taskmgr.repository.TagRepository;
import com.akgondber.taskmgr.repository.UserRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class TagService {

    private static final List<String> DEFAULT_COLORS = List.of(
        "blue", "cyan", "geekblue", "purple", "magenta", "orange", "gold", "lime", "green"
    );

    private final TagRepository tagRepository;
    private final UserRepository userRepository;

    public TagService(TagRepository tagRepository, UserRepository userRepository) {
        this.tagRepository = tagRepository;
        this.userRepository = userRepository;
    }

    private AppUser getUser(String username) {
        return userRepository.findByUsername(username)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    public List<Tag> getOrganizationTags(String username) {
        AppUser user = getUser(username);
        return tagRepository.findAllByOrganizationOrderByNameAsc(user.getOrganization());
    }

    @Transactional
    public Set<Tag> resolveOrCreateTags(Organization org, List<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) {
            return new HashSet<>();
        }

        Set<Tag> result = new HashSet<>();
        for (String rawName : tagNames) {
            if (rawName == null || rawName.isBlank()) continue;

            String cleanName = rawName.trim();
            if (cleanName.length() > 40) {
                cleanName = cleanName.substring(0, 40);
            }

            final String nameToSave = cleanName;
            Tag tag = tagRepository.findByOrganizationAndNameIgnoreCase(org, nameToSave)
                .orElseGet(() -> {
                    String randomColor = DEFAULT_COLORS.get(
                        ThreadLocalRandom.current().nextInt(DEFAULT_COLORS.size())
                    );
                    return tagRepository.save(new Tag(nameToSave, randomColor, org));
                });
            result.add(tag);
        }
        return result;
    }

    @Transactional
    public void deleteTag(Long tagId, String username) {
        AppUser user = getUser(username);
        if (user.getRole() == Role.EMPLOYEE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admins and managers can delete tags");
        }

        Tag tag = tagRepository.findByIdAndOrganization(tagId, user.getOrganization())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tag not found"));

        tagRepository.delete(tag);
    }
}
