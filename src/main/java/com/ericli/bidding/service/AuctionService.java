package com.ericli.bidding.service;

import com.ericli.bidding.exception.ApiException;
import com.ericli.bidding.mapper.AuctionMapper;
import com.ericli.bidding.model.Auction;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuctionService {

    private final AuctionMapper auctionMapper;

    public List<Auction> listAuctions() {
        return auctionMapper.findAll();
    }

    public Auction getAuction(Long id) {
        Auction auction = auctionMapper.findById(id);
        if (auction == null) {
            throw new ApiException("Auction not found: " + id, HttpStatus.NOT_FOUND);
        }
        return auction;
    }
}
