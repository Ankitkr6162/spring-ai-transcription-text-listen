package com.spring.ai.springtranscriptionai.service;


import com.spring.ai.springtranscriptionai.entity.TranscriptionJob;
import com.spring.ai.springtranscriptionai.repository.TranscriptionJobRepository;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.openai.OpenAiAudioTranscriptionModel;
import org.springframework.core.io.FileSystemResource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import ws.schild.jave.Encoder;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.EncoderException;
import ws.schild.jave.encode.AudioAttributes;
import ws.schild.jave.encode.EncodingAttributes;


import java.io.File;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class TranscriptionService {

    private final TranscriptionJobRepository repository;
    private final OpenAiAudioTranscriptionModel whisperModel;
    private final OllamaChatModel ollamaChatModel;

    public TranscriptionService(TranscriptionJobRepository repository,
                                OpenAiAudioTranscriptionModel whisperModel,
                                OllamaChatModel ollamaChatModel) {
        this.repository = repository;
        this.whisperModel = whisperModel;
        this.ollamaChatModel = ollamaChatModel;
    }

    public TranscriptionJob initializeJob() {
        TranscriptionJob job = new TranscriptionJob();
        job.setStatus(TranscriptionJob.JobStatus.PENDING);
        return repository.save(job);
    }

    public Optional<TranscriptionJob> getJob(Long id) {
        return repository.findById(id);
    }

    @Async
    public void processAudioAsync(Long jobId, File uploadedFile) {
        TranscriptionJob job = repository.findById(jobId).orElseThrow();
        File targetWavFile = null;

        try {
            job.setStatus(TranscriptionJob.JobStatus.PROCESSING);
            repository.save(job);

            // 1. Audio Normalization (Convert to 16kHz Mono WAV for local Whisper optimization)
            targetWavFile = File.createTempFile("normalized-", ".wav");
            normalizeAudio(uploadedFile, targetWavFile);

            // 2. Local Whisper Speech-to-Text Call
            String rawText = whisperModel.call(new FileSystemResource(targetWavFile));
            job.setRawTranscription(rawText);
            repository.save(job);

            // 3. Local Ollama LLM Refinement & Formatting
            String prompt = """
                You are an expert editor. Clean up the following raw speech-to-text transcript. 
                Fix obvious grammatical errors, punctuation, capitalization, and formatting breaks. 
                Keep everything accurate to the original intent. Return ONLY the finalized transcript text.
                
                Transcript: %s
                """.formatted(rawText);

            String refinedText = ollamaChatModel.call(prompt);

            // 4. Update Database on Completion
            job.setRefinedTranscription(refinedText);
            job.setStatus(TranscriptionJob.JobStatus.COMPLETED);
            job.setCompletedAt(LocalDateTime.now());

        } catch (Exception e) {
            job.setStatus(TranscriptionJob.JobStatus.FAILED);
            // Log the stacktrace natively for production error tracing
            e.printStackTrace();
        } finally {
            repository.save(job);
            // Clean up temporary files safely from system storage
            if (uploadedFile.exists()) uploadedFile.delete();
            if (targetWavFile != null && targetWavFile.exists()) targetWavFile.delete();
        }
    }

    private void normalizeAudio(File source, File target) throws EncoderException {
        AudioAttributes audio = new AudioAttributes();
        audio.setCodec("pcm_s16le"); // Raw uncompressed audio format
        audio.setSamplingRate(16000); // Optimal processing sample rate for Whisper
        audio.setChannels(1);         // Downmix stereo to single channel mono

        EncodingAttributes attrs = new EncodingAttributes();
        attrs.setOutputFormat("wav");
        attrs.setAudioAttributes(audio);

        Encoder encoder = new Encoder();
        encoder.encode(new MultimediaObject(source), target, attrs);
    }
}
