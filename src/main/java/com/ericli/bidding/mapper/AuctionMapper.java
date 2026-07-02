package com.ericli.bidding.mapper;

import com.ericli.bidding.model.Auction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AuctionMapper {

    List<Auction> findAll();

    Auction findById(@Param("id") Long id);

    void insertAuction(Auction auction);

    void updateStatus(@Param("id") Long id, @Param("status") String status);
}
