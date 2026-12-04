package io.github.janettrich.librarymanagement.copy;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/copies")
public class CopyController {
    private final CopyService copyService;

    public CopyController(CopyService copyService) {
        this.copyService = copyService;
    }

    @GetMapping("/{copyId}")
    public CopyResponse retrieveCopy(@PathVariable long copyId) {
        return copyService.retrieveCopy(copyId);
    }

    @PatchMapping("/{copyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeCopyStatus(@PathVariable Long copyId, @RequestBody @Valid CopyStatusRequest copyRequest) {
        copyService.changeCopyStatus(copyId, copyRequest);
    }
}
