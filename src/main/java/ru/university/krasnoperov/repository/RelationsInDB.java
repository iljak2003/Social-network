package ru.university.krasnoperov.repository;

import java.util.List;
import java.util.UUID;

public class RelationsInDB implements Relations{
    @Override
    public void removeUser(UUID id) {

    }

    @Override
    public void addUser(UUID id) {

    }

    @Override
    public void follow(UUID yourId, UUID idToFollow) {

    }

    @Override
    public void unFollow(UUID yourId, UUID idToUnfollow) {

    }

    @Override
    public void addToBlackList(UUID yourId, UUID idToAddToBL) {

    }

    @Override
    public void removeFromBlackList(UUID yourId, UUID idToRemFrBL) {

    }

    @Override
    public boolean isInBL(UUID firstId, UUID secondId) {
        return false;
    }

    @Override
    public boolean isFriends(UUID firstId, UUID secondId) {
        return false;
    }

    @Override
    public boolean isSub(UUID firstId, UUID secondId) {
        return false;
    }

    @Override
    public List<UUID> getFol(UUID user) {
        return List.of();
    }

    @Override
    public List<UUID> getBL(UUID user) {
        return List.of();
    }
}
