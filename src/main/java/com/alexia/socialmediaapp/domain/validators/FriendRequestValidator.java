package com.alexia.socialmediaapp.domain.validators;

import com.alexia.socialmediaapp.domain.FriendRequest;
import com.alexia.socialmediaapp.exceptions.ValidationException;

public class FriendRequestValidator implements Validator<FriendRequest> {

    @Override
    public void validate(FriendRequest entity) throws ValidationException {
        StringBuilder errors= new StringBuilder();
        if(entity==null)
            throw new ValidationException("Friend request  cannot be null!");

        if(entity.getFromId()==null)
            errors.append("Friend request from id cannot be null!");
        if(entity.getToId()==null)
            errors.append("Friend request to id cannot be null! ");
        if (entity.getFromId() != null && entity.getFromId().equals(entity.getToId()))
            errors.append("Cannot send friend request to yourself! \n");
        if(entity.getStatus()==null)
            errors.append("Status cannot be null \n");
        if(entity.getDate()==null)
            errors.append("Date cannot be null \n");

        if(!errors.isEmpty())
            throw new ValidationException(errors.toString().trim());
    }
}
