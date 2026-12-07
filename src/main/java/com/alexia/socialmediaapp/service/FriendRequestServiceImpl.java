package com.alexia.socialmediaapp.service;

import com.alexia.socialmediaapp.domain.FriendRequest;
import com.alexia.socialmediaapp.domain.FriendRequestStatus;
import com.alexia.socialmediaapp.domain.Friendship;
import com.alexia.socialmediaapp.domain.Tuple;
import com.alexia.socialmediaapp.domain.validators.Validator;
import com.alexia.socialmediaapp.exceptions.ServiceException;
import com.alexia.socialmediaapp.repository.Repository;
import com.alexia.socialmediaapp.utils.observer.Observer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FriendRequestServiceImpl implements FriendRequestService{
    private final Repository<Integer,FriendRequest> repo;
    private final Validator<FriendRequest> validator;
    private final Repository<Tuple<Integer,Integer>, Friendship> repoFriendship;
    private final List<Observer> obs= new ArrayList<>();

    public FriendRequestServiceImpl(Repository<Integer, FriendRequest> repo, Validator<FriendRequest> validator, Repository<Tuple<Integer, Integer>, Friendship> repoFriendship) {
        this.repo = repo;
        this.validator = validator;
        this.repoFriendship = repoFriendship;
    }

    @Override
    public void addFriendRequest(Integer fromId, Integer toId) {

        FriendRequest req= new FriendRequest(fromId,toId);
        validator.validate(req);
        for(FriendRequest r: repo.findAll())
            if((r.getFromId().equals(fromId) && r.getToId().equals(toId) && r.getStatus()== FriendRequestStatus.PENDING)|| (r.getFromId().equals(toId) && r.getToId().equals(fromId) && r.getStatus()== FriendRequestStatus.PENDING))
                throw new ServiceException("Friend request already sent!");

        Tuple<Integer, Integer> friendshipId = new Tuple<>(Math.min(fromId, toId), Math.max(fromId, toId));
        if (repoFriendship.findOne(friendshipId).isPresent()) {
            throw new ServiceException("Users are already friends!");
        }
        repo.save(req);
        notifyObservers();

    }

    @Override
    public Optional<FriendRequest> removeFriendRequest(Integer requestId) {
        Optional<FriendRequest> deleted = repo.delete(requestId);
        if (deleted.isPresent()) {
            notifyObservers();
        }
        return deleted;
    }

    @Override
    public void approveFriendRequest(Integer requestId, Integer responderId) {
        if (requestId == null || responderId == null) throw new IllegalArgumentException("Ids cannot be null!");
        Optional<FriendRequest> req=repo.findOne(requestId);
        if(req.isEmpty())
            throw new ServiceException("Friend request does not exist!");

        FriendRequest request = req.get();
        if (!request.getToId().equals(responderId)) {
            throw new ServiceException("Only the recipient can respond to this request!");
        }
        if (request.getStatus() != FriendRequestStatus.PENDING) {
            throw new ServiceException("Friend request has already been processed!");
        }
        req.get().setStatus(FriendRequestStatus.APPROVED);

        repo.update(req.get());

        repoFriendship.save(new Friendship(req.get().getFromId(),req.get().getToId()));
        notifyObservers();
    }

    @Override
    public void rejectFriendRequest(Integer requestId, Integer responderId) {
        if (requestId == null || responderId == null) throw new IllegalArgumentException("Ids cannot be null!");
        Optional<FriendRequest> req=repo.findOne(requestId);
        if(req.isEmpty())
            throw new ServiceException("Friend request does not exist!");
        FriendRequest request = req.get();
        if (!request.getToId().equals(responderId)) {
            throw new ServiceException("Only the recipient can respond to this request!");
        }
        if (request.getStatus() != FriendRequestStatus.PENDING) {
            throw new ServiceException("Friend request has already been processed!");
        }
        req.get().setStatus(FriendRequestStatus.REJECTED);

        repo.update(req.get());
        notifyObservers();
    }

    @Override
    public Optional<FriendRequest> findFriendRequest(Integer requestId) {
        return repo.findOne(requestId);
    }

    @Override
    public Iterable<FriendRequest> findReceivedRequests(Integer userId) {
        if (userId == null) throw new IllegalArgumentException("User id cannot be null!");
        return repo.findAll((f)->f.getToId().equals(userId));
    }

    @Override
    public void addObserver(Observer o) {
        if (o != null && !obs.contains(o)) {
            obs.add(o);
        }
    }

    @Override
    public void removeObserver(Observer o) {
        if(o!=null)
            obs.remove(o);
    }

    @Override
    public void notifyObservers() {
        obs.forEach(observer -> observer.update("Friend requests updated!"));
    }
}
