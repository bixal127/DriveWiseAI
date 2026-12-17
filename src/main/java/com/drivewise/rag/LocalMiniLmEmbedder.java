package com.drivewise.rag;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Sentence-BERT model all-MiniLM-L6-v2 (quantized, 384 dimensions) running inside the JVM.
 * <p>
 * The model file and its vocabulary come from the LangChain4j model jar. Tokenisation is done in plain Java
 * ({@link WordPieceTokenizer}) and the network runs on Microsoft's ONNX Runtime, so no unsigned native library is
 * needed (Windows Smart App Control blocks those). Sentence embedding = mean of the token vectors (ignoring padding),
 * then scaled to unit length. It is free, needs no API key and works offline. The model is loaded on first use.
 */
@Component
public class LocalMiniLmEmbedder implements TextEmbedder {

    private static final Logger log = LoggerFactory.getLogger(LocalMiniLmEmbedder.class);
    private static final String MODEL = "/all-minilm-l6-v2-q.onnx";
    private static final String TOKENIZER = "/all-minilm-l6-v2-q-tokenizer.json";
    /** all-MiniLM-L6-v2 was trained on inputs of up to 256 word pieces. */
    private static final int MAX_TOKENS = 256;
    /**
     * Texts are embedded one at a time. The quantized model scales its int8 maths over the whole input tensor,
     * so batching (and the padding it needs) would make a text's vector depend on its neighbours.
     */
    private static final int BATCH = 1;

    private volatile Loaded loaded;

    private record Loaded(OrtEnvironment env, OrtSession session, WordPieceTokenizer tokenizer) {
    }

    private Loaded loaded() {
        Loaded l = loaded;
        if (l == null) {
            synchronized (this) {
                if (loaded == null) {
                    loaded = load();
                }
                l = loaded;
            }
        }
        return l;
    }

    private static Loaded load() {
        long start = System.currentTimeMillis();
        try (InputStream model = LocalMiniLmEmbedder.class.getResourceAsStream(MODEL);
             InputStream vocab = LocalMiniLmEmbedder.class.getResourceAsStream(TOKENIZER)) {
            if (model == null || vocab == null) {
                throw new IllegalStateException("Embedding model files not found on the classpath");
            }
            WordPieceTokenizer tokenizer = WordPieceTokenizer.fromHuggingFaceJson(vocab, MAX_TOKENS);
            OrtEnvironment env = OrtEnvironment.getEnvironment();
            OrtSession session = env.createSession(model.readAllBytes(), new OrtSession.SessionOptions());
            log.info("Loaded embedding model all-MiniLM-L6-v2 in {} ms", System.currentTimeMillis() - start);
            return new Loaded(env, session, tokenizer);
        } catch (IOException | OrtException e) {
            throw new IllegalStateException("Could not load the embedding model: " + e.getMessage(), e);
        }
    }

    @Override
    public float[] embed(String text) {
        return embedAll(List.of(text)).getFirst();
    }

    @Override
    public List<float[]> embedAll(List<String> texts) {
        List<float[]> vectors = new ArrayList<>(texts.size());
        for (int i = 0; i < texts.size(); i += BATCH) {
            vectors.addAll(embedBatch(texts.subList(i, Math.min(texts.size(), i + BATCH))));
        }
        return vectors;
    }

    private List<float[]> embedBatch(List<String> texts) {
        Loaded l = loaded();
        int n = texts.size();
        long[][] tokens = new long[n][];
        int width = 0;
        for (int i = 0; i < n; i++) {
            tokens[i] = l.tokenizer().encode(texts.get(i));
            width = Math.max(width, tokens[i].length);
        }
        // Pad every row to the same width; the attention mask marks the real tokens.
        long[][] ids = new long[n][width];
        long[][] mask = new long[n][width];
        long[][] types = new long[n][width];
        for (int i = 0; i < n; i++) {
            System.arraycopy(tokens[i], 0, ids[i], 0, tokens[i].length);
            for (int j = 0; j < tokens[i].length; j++) {
                mask[i][j] = 1;
            }
        }

        try (OnnxTensor idsT = OnnxTensor.createTensor(l.env(), ids);
             OnnxTensor maskT = OnnxTensor.createTensor(l.env(), mask);
             OnnxTensor typesT = OnnxTensor.createTensor(l.env(), types);
             OrtSession.Result result = l.session().run(Map.of(
                     "input_ids", idsT, "attention_mask", maskT, "token_type_ids", typesT))) {
            float[][][] hidden = (float[][][]) result.get(0).getValue(); // [batch][tokens][384]
            List<float[]> vectors = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                vectors.add(VectorMath.normalize(meanPool(hidden[i], tokens[i].length)));
            }
            return vectors;
        } catch (OrtException e) {
            throw new IllegalStateException("Embedding failed: " + e.getMessage(), e);
        }
    }

    private static float[] meanPool(float[][] tokenVectors, int realTokens) {
        float[] sum = new float[tokenVectors[0].length];
        for (int t = 0; t < realTokens; t++) {
            for (int d = 0; d < sum.length; d++) {
                sum[d] += tokenVectors[t][d];
            }
        }
        for (int d = 0; d < sum.length; d++) {
            sum[d] /= realTokens;
        }
        return sum;
    }
}
