-- KEYS[1] = bucket key
-- ARGV[1] = capacity, ARGV[2] = refill tokens per second
-- returns {allowed (0/1), remaining, retry_after_ms}

local key = KEYS[1]
local capacity = tonumber(ARGV[1])
local refill_per_sec = tonumber(ARGV[2])

local t = redis.call('TIME')
local now_ms = tonumber(t[1]) * 1000 + math.floor(tonumber(t[2]) / 1000)

local data = redis.call('HMGET', key, 'tokens', 'ts')
local tokens = tonumber(data[1])
local ts = tonumber(data[2])

if tokens == nil or ts == nil then
  tokens = capacity
  ts = now_ms
end

local elapsed_ms = math.max(0, now_ms - ts)
tokens = math.min(capacity, tokens + (elapsed_ms / 1000) * refill_per_sec)

local allowed = 0
local retry_ms = 0
if tokens >= 1 then
  tokens = tokens - 1
  allowed = 1
else
  retry_ms = math.ceil((1 - tokens) / refill_per_sec * 1000)
end

redis.call('HSET', key, 'tokens', tostring(tokens), 'ts', tostring(now_ms))

-- idle long enough to be full again == a new bucket, so the key can expire
local ttl_ms = math.ceil(capacity / refill_per_sec * 1000) + 1000
redis.call('PEXPIRE', key, ttl_ms)

return {allowed, math.floor(tokens), retry_ms}