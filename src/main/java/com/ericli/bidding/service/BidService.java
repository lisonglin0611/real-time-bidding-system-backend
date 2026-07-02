package com.ericli.bidding.service;

import com.ericli.bidding.dto.CurrentBidResponse;
import com.ericli.bidding.exception.ApiException;
import com.ericli.bidding.messaging.BidEvent;
import com.ericli.bidding.messaging.SqsBidEventProducer;
import com.ericli.bidding.model.Auction;
import com.ericli.bidding.model.Bid;
import com.ericli.bidding.repository.BidRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BidService {

    private static final String CACHE_KEY_PREFIX = "auction:";
    private static final String CACHE_KEY_SUFFIX = ":highestBid";

    private final RedisTemplate<String, Object> redisTemplate;
    private final BidRepository bidRepository;
    private final SqsBidEventProducer bidEventProducer;
    private final AuctionService auctionService;

    // Per-auction locks keep bid comparison + update atomic within this
    // instance. In a multi-instance deployment this would be replaced
    // with a Redis-based distributed lock (e.g. Redisson) or a Lua
    // script executed atomically on the Redis server.
    private final ConcurrentHashMap<Long, ReentrantLock> auctionLocks = new ConcurrentHashMap<>();

    public CurrentBidResponse placeBid(Long auctionId, Long userId, String username, BigDecimal amount) {
        Auction auction = auctionService.getAuction(auctionId);

        if (!"ACTIVE".equals(auction.getStatus())) {
            throw new ApiException("This auction is no longer active", HttpStatus.BAD_REQUEST);
        }
        if (LocalDateTime.now().isAfter(auction.getEndTime())) {
            throw new ApiException("This auction has already ended", HttpStatus.BAD_REQUEST);
        }

        ReentrantLock lock = auctionLocks.computeIfAbsent(auctionId, id -> new ReentrantLock());
        lock.lock();
        try {
            CurrentBidResponse current = getCurrentBid(auctionId);
            BigDecimal currentHighest = current != null ? current.getHighestBid() : auction.getStartingPrice();

            if (amount.compareTo(currentHighest) <= 0) {
                throw new ApiException(
                        "Bid must be higher than the current highest bid ($" + currentHighest + ")",
                        HttpStatus.BAD_REQUEST);
            }

            long now = System.currentTimeMillis();

            // 1. Persist the bid record durably in DynamoDB.
            Bid bid = new Bid(auctionId.toString(), now + "#" + UUID.randomUUID(), userId, username, amount, now);
            bidRepository.save(bid);

            // 2. Update the low-latency Redis cache so reads (polling) are fast.
            CurrentBidResponse updated = new CurrentBidResponse(auctionId, amount, username, now);
            redisTemplate.opsForValue().set(cacheKey(auctionId), updated);

            // 3. Publish an async event for downstream processing
            //    (notifications, analytics) without blocking this request.
            bidEventProducer.publishBidPlaced(new BidEvent(auctionId.toString(), userId, username, amount, now));

            return updated;
        } finally {
            lock.unlock();
        }
    }

    public CurrentBidResponse getCurrentBid(Long auctionId) {
        Object cached = redisTemplate.opsForValue().get(cacheKey(auctionId));
        if (cached instanceof CurrentBidResponse response) {
            return response;
        }

        // Cache miss: fall back to the auction's starting price.
        Auction auction = auctionService.getAuction(auctionId);
        return new CurrentBidResponse(auctionId, auction.getStartingPrice(), null, null);
    }

    public List<BidHistoryEntry> getBidHistory(Long auctionId) {
        return bidRepository.findByAuctionId(auctionId.toString()).stream()
                .map(b -> new BidHistoryEntry(b.getUsername(), b.getAmount(), b.getTimestamp()))
                .collect(Collectors.toList());
    }

    private String cacheKey(Long auctionId) {
        return CACHE_KEY_PREFIX + auctionId + CACHE_KEY_SUFFIX;
    }

    public record BidHistoryEntry(String username, BigDecimal amount, Long timestamp) {
    }
}
