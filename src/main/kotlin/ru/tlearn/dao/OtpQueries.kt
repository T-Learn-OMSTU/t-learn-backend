package ru.tlearn.dao

object OtpQueries {
    const val ACQUIRE_SEND_PERMIT_SCRIPT =
        """
        if redis.call('EXISTS', KEYS[1]) == 1 then
            return 1
        end

        local emailCount = redis.call('INCR', KEYS[2])
        if emailCount == 1 then
            redis.call('EXPIRE', KEYS[2], ARGV[3])
        end

        if emailCount > tonumber(ARGV[4]) then
            return 2
        end

        local ipCount = redis.call('INCR', KEYS[3])
        if ipCount == 1 then
            redis.call('EXPIRE', KEYS[3], ARGV[3])
        end

        if ipCount > tonumber(ARGV[5]) then
            return 3
        end

        redis.call(
            'SET',
            KEYS[1],
            ARGV[1],
            'PX',
            ARGV[2]
        )

        return 0
        """

    const val CREATE_OR_REPLACE_OTP_SCRIPT =
        """
        local oldRequestId = redis.call('GET', KEYS[1])

        if oldRequestId and oldRequestId ~= ARGV[1] then
            redis.call(
                'DEL',
                'otp:req:' .. oldRequestId,
                'otp:attempts:' .. oldRequestId
            )
        end

        redis.call(
            'HSET',
            KEYS[2],
            'email',
            ARGV[2],
            'code_hash',
            ARGV[3]
        )

        redis.call('PEXPIRE', KEYS[2], ARGV[4])

        redis.call(
            'SET',
            KEYS[1],
            ARGV[1],
            'PX',
            ARGV[4]
        )

        return 1
        """

    const val CLEANUP_FAILED_SEND_SCRIPT =
        """
        redis.call('DEL', KEYS[1], KEYS[2])

        if redis.call('GET', KEYS[3]) == ARGV[1] then
            redis.call('DEL', KEYS[3])
        end

        if redis.call('GET', KEYS[4]) == ARGV[1] then
            redis.call('DEL', KEYS[4])
        end

        return 1
        """

    const val CONSUME_OTP_SCRIPT =
        """
        local email  = redis.call('HGET', KEYS[1], 'email')
        local stored = redis.call('HGET', KEYS[1], 'code_hash')
        if not stored then
            return {'EXPIRED'}
        end
        
        local attempts = tonumber(redis.call('GET', KEYS[2]) or '0')
        if attempts >= tonumber(ARGV[3]) then
            return {'TOO_MANY_ATTEMPTS'}
        end
        
        redis.call('INCR', KEYS[2])
        if redis.call('PTTL', KEYS[2]) == -1 then
            redis.call('PEXPIRE', KEYS[2], tonumber(ARGV[4]))
        end
        
        if stored ~= ARGV[2] then
            return {'INVALID'}
        end
        
        redis.call('DEL', KEYS[1])
        redis.call('DEL', KEYS[2])
        
        if redis.call('GET', 'otp:current:' .. email) == ARGV[1] then
            redis.call('DEL', 'otp:current:' .. email)
        end
        if redis.call('GET', 'otp:retry:' .. email) == ARGV[1] then
            redis.call('DEL', 'otp:retry:' .. email)
        end
        
        return {'SUCCESS', email}
        """
}
