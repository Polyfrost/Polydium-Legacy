package org.polyfrost.polydium.client

import io.netty.handler.codec.dns.DefaultDnsQuestion
import io.netty.handler.codec.dns.DefaultDnsRecordDecoder
import io.netty.handler.codec.dns.DnsRawRecord
import io.netty.handler.codec.dns.DnsRecord
import io.netty.handler.codec.dns.DnsRecordType
import io.netty.resolver.dns.DnsNameResolver
import io.netty.resolver.dns.DnsNameResolverTimeoutException
import io.netty.util.ReferenceCountUtil
import io.netty.util.concurrent.FutureListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.function.BiConsumer

// Kept apart from SrvLookup because these Netty classes only exist when Sarcio is installed.
internal object NettySrv {
    private const val DEFAULT_PORT = 25565
    private const val NEGATIVE_TTL_SECONDS = 60L
    private val CACHE = ConcurrentHashMap<String, Cached>()
    private var resolver: DnsNameResolver? = null

    private class Cached(val host: String, val port: Int, val expiresAt: Long)

    fun init() {
        val field = Class.forName("dev.rdh.sarcio.util.AsyncServerPinger\$Dns").getDeclaredField("RESOLVER")
        field.isAccessible = true
        resolver = field.get(null) as DnsNameResolver?
    }

    fun resolve(host: String, done: BiConsumer<String, Int>) {
        val cached = CACHE[host]
        if (cached != null && cached.expiresAt - System.nanoTime() > 0) {
            done.accept(cached.host, cached.port)
            return
        }
        val question = DefaultDnsQuestion("_minecraft._tcp.$host", DnsRecordType.SRV)
        checkNotNull(resolver).resolveAll(question).addListener(
            FutureListener<List<DnsRecord>> { future ->
                var target = host
                var port = DEFAULT_PORT
                var ttl = NEGATIVE_TTL_SECONDS
                var decoded = false
                try {
                    if (future.isSuccess) {
                        for (record in future.now) {
                            try {
                                if (!decoded && record is DnsRawRecord) {
                                    val data = record.content().duplicate().skipBytes(4)
                                    port = data.readUnsignedShort()
                                    target = DefaultDnsRecordDecoder.decodeName(data)
                                    ttl = record.timeToLive()
                                    decoded = true
                                }
                            } catch (_: RuntimeException) {
                                target = host
                                port = DEFAULT_PORT
                            } finally {
                                ReferenceCountUtil.release(record)
                            }
                        }
                    }
                    if (future.isSuccess || future.cause() !is DnsNameResolverTimeoutException) {
                        CACHE[host] = Cached(target, port, System.nanoTime() + TimeUnit.SECONDS.toNanos(ttl))
                    }
                } finally {
                    done.accept(target, port)
                }
            },
        )
    }
}
