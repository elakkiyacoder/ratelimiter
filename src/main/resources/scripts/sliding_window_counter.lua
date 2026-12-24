-- KEYS[1] = window key
-- ARGV[1] = limit, ARGV[2] = window size in ms
-- returns {allowed (0/1), remaining, retry_after_ms}

local key = KEYS[1]
local limit = tonumber(ARGV[1])
local window_ms = tonumber(ARGV[2])

local t = redis.call('TIME')
local now = tonumber(t[1]) * 1000 + math.floor(tonumber(t[2]) / 1000)
local current_start = now - (now % window_ms)

local data = redis.call('HMGET', key, 'start', 'curr', 'prev')
local start = tonumber(data[1])
local curr = tonumber(data[2]) or 0
local prev = tonumber(data[3]) or 0

if start == nil then
  start = current_start
  curr = 0
  prev = 0
elseif current_start ~= start then
  if current_start - start == window_ms then
    prev = curr          -- moved exactly one window forward
  else
    prev = 0             -- gap of 2+ windows, nothing carries over
  end
  curr = 0
  start = current_start
end

local weight = 1 - (now - start) / window_ms
local estimated = prev * weight + curr

local allowed = 0
local remaining = 0
local retry_ms = 0

if estimated + 1 <= limit then
  curr = curr + 1
  allowed = 1
  remaining = math.max(0, math.floor(limit - (estimated + 1)))
else
  local target
  if prev > 0 and curr + 1 <= limit then
    local needed = (limit - curr - 1) / prev
    target = start + (1 - needed) * window_ms
  else
    local needed = (limit - 1) / curr
    target = start + window_ms + (1 - needed) * window_ms
  end
  retry_ms = math.max(1, math.ceil(target - now))
end

redis.call('HSET', key, 'start', tostring(start), 'curr', tostring(curr), 'prev', tostring(prev))
redis.call('PEXPIRE', key, window_ms * 2)   -- after 2 idle windows, state is empty anyway

return {allowed, remaining, retry_ms}